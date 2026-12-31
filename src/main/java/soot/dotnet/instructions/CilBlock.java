package soot.dotnet.instructions;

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

import java.util.ArrayList;

import soot.Body;
import soot.RefType;
import soot.SootMethod;
import soot.Unit;
import soot.UnitPatchingChain;
import soot.Value;
import soot.dotnet.exceptions.NoExpressionInstructionException;
import soot.dotnet.members.method.DotnetBody;
import soot.dotnet.proto.ProtoIlInstructions;
import soot.jimple.Jimple;
import soot.options.Options;
import soot.tagkit.LineNumberTag;

/**
 * ILSpy opcode Block BlockContainer -> Block
 */
public class CilBlock implements CilInstruction {

  private final ProtoIlInstructions.IlBlock block;
  private final DotnetBody dotnetBody;

  public CilBlockContainer getDeclaredBlockContainer() {
    return blockContainer;
  }

  private final CilBlockContainer blockContainer;
  private Unit entryUnit = null;

  public CilBlock(ProtoIlInstructions.IlBlock block, DotnetBody dotnetBody, CilBlockContainer blockContainer) {
    this.block = block;
    this.dotnetBody = dotnetBody;
    this.blockContainer = blockContainer;
  }

  @Override
  public void jimplify(Body jb) {
    boolean setBlockGotoStmt = false;

    Body jbTmp = Jimple.v().newBody();
    jbTmp.setMethod(new SootMethod("", new ArrayList<>(), RefType.v(""))); // Set dummy method

    for (ProtoIlInstructions.IlInstructionMsg instruction : block.getListOfIlInstructionsList()) {
      CilInstruction cilInstruction = CilInstructionFactory.fromInstructionMsg(instruction, dotnetBody, this);
      Unit previous = jbTmp.getUnits().isEmpty() ? null : jbTmp.getUnits().getLast();
      cilInstruction.jimplify(jbTmp);
      addLineNumbers(jbTmp, previous, instruction.getStartLine());

      // register block with target_name
      if (!setBlockGotoStmt && jbTmp.getUnits().size() != 0) {
        setBlockGotoStmt = true;
        entryUnit = jbTmp.getUnits().getFirst();
        dotnetBody.blockEntryPointsManager.putBlockEntryPoint(getBlockName(), entryUnit);
        blockContainer.blockEntryPointsManager.putBlockEntryPoint(getBlockName(), entryUnit);
      }
    }

    // register block target_name end
    if (jbTmp.getUnits().size() != 0) {
      dotnetBody.blockEntryPointsManager.putBlockEntryPoint("END_" + getBlockName(), jbTmp.getUnits().getLast());
      blockContainer.blockEntryPointsManager.putBlockEntryPoint("END_" + getBlockName(), entryUnit);
    }

    jb.getUnits().addAll(jbTmp.getUnits());
    jb.getLocals().addAll(jbTmp.getLocals());
    jb.getTraps().addAll(jbTmp.getTraps());
  }

  /**
   * Adds the source line to all units behind the given one. Units of nested blocks already have a more precise one.
   */
  private static void addLineNumbers(Body jb, Unit previous, int line) {
    if (line <= 0 || !Options.v().keep_line_number()) {
      return;
    }
    UnitPatchingChain units = jb.getUnits();
    if (units.isEmpty()) {
      return;
    }
    for (Unit u = previous == null ? units.getFirst() : units.getSuccOf(previous); u != null; u = units.getSuccOf(u)) {
      if (!u.hasTag(LineNumberTag.NAME)) {
        u.addTag(new LineNumberTag(line));
      }
    }
  }

  @Override
  public Value jimplifyExpr(Body jb) {
    throw new NoExpressionInstructionException();
  }

  public String getBlockName() {
    return block.getBlockName();
  }

  public Unit getEntryUnit() {
    if (entryUnit == null) {
      throw new RuntimeException("getEntryUnit() was called before jimplifying!");
    }
    return entryUnit;
  }
}
