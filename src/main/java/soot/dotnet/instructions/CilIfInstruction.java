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

import soot.Body;
import soot.Local;
import soot.Unit;
import soot.Value;
import soot.dotnet.exceptions.NoExpressionInstructionException;
import soot.dotnet.members.method.DotnetBody;
import soot.dotnet.proto.ProtoIlInstructions;
import soot.dotnet.proto.ProtoIlInstructions.IlInstructionMsg.IlOpCode;
import soot.jimple.ConditionExpr;
import soot.jimple.IntConstant;
import soot.jimple.Jimple;
import soot.jimple.NopStmt;

/**
 *
 */
public class CilIfInstruction extends AbstractCilnstruction {
  public CilIfInstruction(ProtoIlInstructions.IlInstructionMsg instruction, DotnetBody dotnetBody, CilBlock cilBlock) {
    super(instruction, dotnetBody, cilBlock);
  }

  @Override
  public void jimplify(Body jb) {
    CilInstruction cilExpr = CilInstructionFactory.fromInstructionMsg(instruction.getCondition(), dotnetBody, cilBlock);
    Value condition = cilExpr.jimplifyExpr(jb);

    // if condition only accepts ConditionExpr and not JimpleLocals
    Value eqExpr;
    if (condition instanceof ConditionExpr) {
      eqExpr = condition;
    } else {
      // Store expression to local variable and check if true in second instruction
      Local tmpLocalCond = dotnetBody.variableManager.localGenerator.generateLocal(condition.getType());
      jb.getUnits().add(Jimple.v().newAssignStmt(tmpLocalCond, condition));
      eqExpr = Jimple.v().newNeExpr(tmpLocalCond, IntConstant.v(0));
    }

    Jimple j = Jimple.v();
    Unit target = createJumpTarget(instruction.getTrueInst());
    if (target != null) {
      jb.getUnits().add(j.newIfStmt(eqExpr, target));
      jimplifyFalseInstruction(jb);
      return;
    }

    // e.g. if (comp.i4(ldloc capacity == ldloc num5)) leave IL_0000 (nop)
    NopStmt trueStart = j.newNopStmt();
    NopStmt end = j.newNopStmt();
    jb.getUnits().add(j.newIfStmt(eqExpr, trueStart));
    jimplifyFalseInstruction(jb);
    jb.getUnits().add(j.newGotoStmt(end));
    jb.getUnits().add(trueStart);
    CilInstructionFactory.fromInstructionMsg(instruction.getTrueInst(), dotnetBody, cilBlock).jimplify(jb);
    jb.getUnits().add(end);
  }

  private void jimplifyFalseInstruction(Body jb) {
    if (instruction.hasFalseInst() && instruction.getFalseInst().getOpCode() != IlOpCode.NOP) {
      CilInstructionFactory.fromInstructionMsg(instruction.getFalseInst(), dotnetBody, cilBlock).jimplify(jb);
    }
  }

  @Override
  public Value jimplifyExpr(Body jb) {
    throw new NoExpressionInstructionException(instruction);
  }
}
