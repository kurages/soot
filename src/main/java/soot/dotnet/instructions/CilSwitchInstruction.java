package soot.dotnet.instructions;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/*-
 * #%L
 * Soot - a J*va Optimization Framework
 * %%
 * Copyright (C) 2022 Fraunhofer SIT
 * %%
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation, either version 2.1 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Lesser Public License for more details.
 *
 * You should have received a copy of the GNU General Lesser Public
 * License along with this program.  If not, see
 * <http://www.gnu.org/licenses/lgpl-2.1.html>.
 * #L%
 */

import soot.Body;
import soot.LongType;
import soot.ULongType;
import soot.Unit;
import soot.Value;
import soot.dotnet.exceptions.NoExpressionInstructionException;
import soot.dotnet.members.method.DotnetBody;
import soot.dotnet.proto.ProtoIlInstructions;
import soot.dotnet.proto.ProtoIlInstructions.IlInstructionMsg.IlStackType;
import soot.jimple.Constant;
import soot.jimple.IntConstant;
import soot.jimple.Jimple;
import soot.jimple.LongConstant;
import soot.jimple.NopStmt;

public class CilSwitchInstruction extends AbstractCilnstruction {
  /** Largest number of keys of a single interval that are listed in a switch statement. */
  private static final int MAX_ENUMERATED_KEYS = 256;

  public CilSwitchInstruction(ProtoIlInstructions.IlInstructionMsg instruction, DotnetBody dotnetBody, CilBlock cilBlock) {
    super(instruction, dotnetBody, cilBlock);
  }

  @Override
  public void jimplify(Body jb) {
    CilInstruction cilExpr = CilInstructionFactory.fromInstructionMsg(instruction.getKeyInstr(), dotnetBody, cilBlock);
    Value key = cilExpr.jimplifyExpr(jb);
    // default target
    Unit defaultInstruct = Jimple.v().newNopStmt(); // dummy
    switch (instruction.getDefaultInst().getOpCode()) {
      case BRANCH:
        cilBlock.getDeclaredBlockContainer().blockEntryPointsManager.gotoTargetsInBody.put(defaultInstruct,
            instruction.getDefaultInst().getTargetLabel());
        break;
      case LEAVE:
        if (cilBlock.getDeclaredBlockContainer().isChildBlockContainer()
            && !instruction.getDefaultInst().getTargetLabel().equals("IL_0000")) {
          defaultInstruct = cilBlock.getDeclaredBlockContainer().getSkipBlockContainerStmt(); // if child blockcontainer,
                                                                                              // jump to end of it
        } else {
          dotnetBody.blockEntryPointsManager.gotoTargetsInBody.put(defaultInstruct, "RETURNLEAVE");
        }
        break;
      default:
        throw new RuntimeException(
            "CilSwitchInstruction: Opcode " + instruction.getDefaultInst().getOpCode().name() + " not implemented!");
    }

    List<Unit> targets = new ArrayList<>();
    for (ProtoIlInstructions.IlSwitchSectionMsg section : instruction.getSwitchSectionsList()) {
      NopStmt nopStmt = Jimple.v().newNopStmt(); // dummy target
      switch (section.getTargetInstr().getOpCode()) {
        case BRANCH:
          targets.add(nopStmt);
          cilBlock.getDeclaredBlockContainer().blockEntryPointsManager.gotoTargetsInBody.put(nopStmt,
              section.getTargetInstr().getTargetLabel());
          break;
        case LEAVE:
          if (cilBlock.getDeclaredBlockContainer().isChildBlockContainer()
              && !section.getTargetInstr().getTargetLabel().equals("IL_0000")) {
            targets.add(cilBlock.getDeclaredBlockContainer().getSkipBlockContainerStmt());
          } else {
            targets.add(nopStmt);
            dotnetBody.blockEntryPointsManager.gotoTargetsInBody.put(nopStmt, "RETURNLEAVE");
          }
          break;
        default:
          throw new RuntimeException(
              "CilSwitchInstruction: Opcode " + section.getTargetInstr().getOpCode().name() + " not implemented!");
      }
    }

    key = simplifyComplexExpression(jb, key);
    addJumps(jb, key, targets, defaultInstruct);
  }

  /**
   * Adds the jumps for all sections. Sections with few keys become a switch statement. The intervals of the other ones are
   * checked before by comparing their bounds, since they may contain billions of keys.
   */
  private void addJumps(Body jb, Value key, List<Unit> targets, Unit defaultTarget) {
    Jimple j = Jimple.v();
    boolean isLong = is64Bit(key);
    TreeMap<Integer, Unit> keys = new TreeMap<>();
    for (int i = 0; i < targets.size(); i++) {
      ProtoIlInstructions.IlSwitchSectionMsg section = instruction.getSwitchSections(i);
      // the labels are the signed values already, even if the key is unsigned
      long start = section.getLabel();
      long end = section.getEndLabel();
      if (!isLong) {
        start = Math.max(start, Integer.MIN_VALUE);
        end = Math.min(end, Integer.MAX_VALUE);
      }
      if (start <= end) {
        addInterval(jb, key, isLong, start, end, targets.get(i), keys);
      }
    }

    if (keys.isEmpty()) {
      jb.getUnits().add(j.newGotoStmt(defaultTarget));
      return;
    }
    List<Unit> keyTargets = new ArrayList<>(keys.values());
    int low = keys.firstKey();
    int high = keys.lastKey();
    if ((long) high - low + 1 == keys.size()) {
      jb.getUnits().add(j.newTableSwitchStmt(key, low, high, keyTargets, defaultTarget));
    } else {
      List<IntConstant> values = new ArrayList<>();
      for (int k : keys.keySet()) {
        values.add(IntConstant.v(k));
      }
      jb.getUnits().add(j.newLookupSwitchStmt(key, values, keyTargets, defaultTarget));
    }
  }

  /**
   * The type of the key alone is not sufficient, since it may be an enum.
   */
  private boolean is64Bit(Value key) {
    return instruction.getResultType() == IlStackType.I8_STACK || key.getType() instanceof LongType
        || key.getType() instanceof ULongType;
  }

  /**
   * Adds the keys of a small interval to the map, and comparisons for any other interval to the body.
   */
  private void addInterval(Body jb, Value key, boolean isLong, long start, long end, Unit target,
      Map<Integer, Unit> keys) {
    Jimple j = Jimple.v();
    // the difference overflows for huge intervals
    if (!isLong && end - start >= 0 && end - start < MAX_ENUMERATED_KEYS) {
      for (long k = start; k <= end; k++) {
        keys.put((int) k, target);
      }
    } else if (start == end) {
      jb.getUnits().add(j.newIfStmt(j.newEqExpr(key, constant(start, isLong)), target));
    } else {
      NopStmt next = j.newNopStmt();
      jb.getUnits().add(j.newIfStmt(j.newLtExpr(key, constant(start, isLong)), next));
      jb.getUnits().add(j.newIfStmt(j.newLeExpr(key, constant(end, isLong)), target));
      jb.getUnits().add(next);
    }
  }

  private static Constant constant(long value, boolean isLong) {
    return isLong ? LongConstant.v(value) : IntConstant.v((int) value);
  }

  @Override
  public Value jimplifyExpr(Body jb) {
    throw new NoExpressionInstructionException(instruction);
  }
}
