package soot.dotnet;

/*-
 * #%L
 * Soot - a J*va Optimization Framework
 * %%
 * Copyright (C) 2026 Marc Miltenberger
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

import soot.Trap;
import soot.Unit;
import soot.Value;
import soot.jimple.AddExpr;
import soot.jimple.AssignStmt;
import soot.jimple.BinopExpr;
import soot.jimple.EqExpr;
import soot.jimple.GeExpr;
import soot.jimple.GotoStmt;
import soot.jimple.GtExpr;
import soot.jimple.IdentityStmt;
import soot.jimple.IfStmt;
import soot.jimple.IntConstant;
import soot.jimple.InvokeExpr;
import soot.jimple.JimpleBody;
import soot.jimple.LeExpr;
import soot.jimple.LtExpr;
import soot.jimple.NeExpr;
import soot.jimple.NullConstant;
import soot.jimple.ParameterRef;
import soot.jimple.ReturnStmt;
import soot.jimple.ReturnVoidStmt;
import soot.jimple.Stmt;
import soot.jimple.StringConstant;
import soot.jimple.SwitchStmt;
import soot.jimple.ThrowStmt;
import soot.options.Options;

/**
 * Finally blocks have to be executed on every path that leaves the try block. The tests run the generated Jimple and check
 * the order of the calls.
 */
public class DotnetFinallyTest extends AbstractDotnetTestingFramework {

  @Before
  public void reportErrors() {
    // otherwise a failure would only result in a dummy body
    Options.v().set_ignore_methodsource_error(false);
  }

  /** Runs the body without exceptions. The result has the logged letters followed by the returned value. */
  private static String run(JimpleBody b, int argument) {
    StringBuilder log = new StringBuilder();
    Map<Value, Integer> locals = new HashMap<>();
    Unit u = b.getUnits().getFirst();
    for (int steps = 0; steps < 1000; steps++) {
      if (((Stmt) u).containsInvokeExpr()) {
        InvokeExpr e = ((Stmt) u).getInvokeExpr();
        if (e.getMethodRef().getName().equals("Log")) {
          log.append(((StringConstant) e.getArg(0)).value);
        } else if (e.getMethodRef().getName().equals("Dispose")) {
          log.append("D");
        }
      }
      if (u instanceof ReturnVoidStmt) {
        return log.toString();
      } else if (u instanceof ReturnStmt) {
        return log.toString() + evaluate(((ReturnStmt) u).getOp(), locals);
      } else if (u instanceof GotoStmt) {
        u = ((GotoStmt) u).getTarget();
      } else if (u instanceof SwitchStmt) {
        u = ((SwitchStmt) u).getTargetForValue(evaluate(((SwitchStmt) u).getKey(), locals));
      } else if (u instanceof IfStmt && evaluate(((IfStmt) u).getCondition(), locals) == 1) {
        u = ((IfStmt) u).getTarget();
      } else {
        assertTrue("Unexpected " + u, !(u instanceof ThrowStmt));
        if (u instanceof AssignStmt) {
          locals.put(((AssignStmt) u).getLeftOp(), evaluate(((AssignStmt) u).getRightOp(), locals));
        } else if (u instanceof IdentityStmt && ((IdentityStmt) u).getRightOp() instanceof ParameterRef) {
          locals.put(((IdentityStmt) u).getLeftOp(), argument);
        }
        u = b.getUnits().getSuccOf(u);
      }
    }
    throw new AssertionError("No result in " + b);
  }

  private static int evaluate(Value v, Map<Value, Integer> locals) {
    if (v instanceof IntConstant) {
      return ((IntConstant) v).value;
    } else if (v instanceof NullConstant) {
      return 0;
    } else if (v instanceof BinopExpr) {
      int left = evaluate(((BinopExpr) v).getOp1(), locals);
      int right = evaluate(((BinopExpr) v).getOp2(), locals);
      if (v instanceof AddExpr) {
        return left + right;
      }
      boolean result = v instanceof EqExpr && left == right || v instanceof NeExpr && left != right
          || v instanceof LtExpr && left < right || v instanceof LeExpr && left <= right
          || v instanceof GtExpr && left > right || v instanceof GeExpr && left >= right;
      return result ? 1 : 0;
    }
    // objects are not null
    return locals.getOrDefault(v, 1);
  }

  private static void assertCalls(String method, int argument, String expected) {
    JimpleBody b = body(testClass("FinallyBlocks"), method, 1);
    assertEquals(method + "(" + argument + ") in " + b, expected, run(b, argument));
  }

  @Test
  public void endOfTryBlock() {
    assertCalls("FallThrough", 0, "tfe");
    assertCalls("Condition", 4, "tge");
    assertCalls("Condition", 3, "tle");
  }

  @Test
  public void returnStatements() {
    assertCalls("Return", 1, "f1");
    assertCalls("Return", 0, "tfe2");
    assertCalls("ReturnVoid", 1, "f");
    assertCalls("ReturnVoid", 0, "tfe");
    assertCalls("ReturnValueIsKept", 7, "f7");
  }

  @Test
  public void loops() {
    assertCalls("Loop", 9, "tfltfltfltfle");
    assertCalls("Loop", 1, "tflffe");
  }

  @Test
  public void nestedBlocks() {
    assertCalls("Nested", 1, "aio");
    assertCalls("Nested", 0, "abicoe");
    assertCalls("InFinally", 0, "tabe");
  }

  @Test
  public void catchAndFinally() {
    assertCalls("Catch", 0, "tfe");
  }

  @Test
  public void switchInTryBlock() {
    assertCalls("Switch", 1, "1fe");
    assertCalls("Switch", 2, "2fe");
    assertCalls("Switch", 3, "f");
    assertCalls("Switch", 4, "4fe");
    assertCalls("Switch", 5, "fe");
  }

  @Test
  public void usingDisposesResource() {
    assertCalls("Using", 0, "tDe");
  }

  @Test
  public void typeConstantInTryBlock() {
    // requires the exceptions of .NET instead of the ones of the JVM
    JimpleBody b = body(testClass("FinallyBlocks"), "TypeOf", 1);
    assertEquals(1, b.getTraps().size());
    assertJimple(b, "class \"");
  }

  @Test
  public void exceptionsRunFinallyBlockOnce() {
    JimpleBody b = body(testClass("FinallyBlocks"), "FallThrough", 1);

    assertEquals(1, b.getTraps().size());
    Trap trap = b.getTraps().getFirst();
    StringBuilder log = new StringBuilder();
    Unit u = trap.getHandlerUnit();
    for (; !(u instanceof ThrowStmt); u = b.getUnits().getSuccOf(u)) {
      if (((Stmt) u).containsInvokeExpr()) {
        log.append(((StringConstant) ((Stmt) u).getInvokeExpr().getArg(0)).value);
      }
    }
    assertEquals("f", log.toString());

    // neither the copies nor the code behind are guarded by the handler
    for (u = trap.getBeginUnit(); u != trap.getEndUnit(); u = b.getUnits().getSuccOf(u)) {
      assertTrue("Unexpected guarded unit " + u, !((Stmt) u).containsInvokeExpr() || u.toString().contains("\"t\""));
    }
  }
}
