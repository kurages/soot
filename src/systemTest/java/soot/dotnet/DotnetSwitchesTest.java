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

import java.util.List;

import org.junit.Before;
import org.junit.Test;

import soot.Unit;
import soot.Value;
import soot.jimple.ConditionExpr;
import soot.jimple.EqExpr;
import soot.jimple.GotoStmt;
import soot.jimple.GtExpr;
import soot.jimple.IdentityStmt;
import soot.jimple.IfStmt;
import soot.jimple.IntConstant;
import soot.jimple.JimpleBody;
import soot.jimple.LeExpr;
import soot.jimple.LongConstant;
import soot.jimple.LookupSwitchStmt;
import soot.jimple.LtExpr;
import soot.jimple.NeExpr;
import soot.jimple.ReturnStmt;
import soot.jimple.SwitchStmt;
import soot.options.Options;

/**
 * Switches over sparse and large sets of keys.
 */
public class DotnetSwitchesTest extends AbstractDotnetTestingFramework {

  @Before
  public void reportErrors() {
    // otherwise a failure would only result in a dummy body
    Options.v().set_ignore_methodsource_error(false);
    // locals of unsigned types are rejected by the validator
    Options.v().set_validate(false);
  }

  /**
   * Runs the body, which must only consist of jumps depending on the parameter, and returns its result.
   */
  private static int run(JimpleBody b, long argument) {
    Unit u = b.getUnits().getFirst();
    for (int steps = 0; steps < 1000; steps++) {
      if (u instanceof ReturnStmt) {
        return ((IntConstant) ((ReturnStmt) u).getOp()).value;
      } else if (u instanceof GotoStmt) {
        u = ((GotoStmt) u).getTarget();
      } else if (u instanceof SwitchStmt) {
        assertEquals("A switch has int keys only", (int) argument, argument);
        u = ((SwitchStmt) u).getTargetForValue((int) argument);
      } else if (u instanceof IfStmt && holds((ConditionExpr) ((IfStmt) u).getCondition(), argument)) {
        u = ((IfStmt) u).getTarget();
      } else {
        assertTrue("Unexpected statement " + u, u instanceof IfStmt || u instanceof IdentityStmt);
        u = b.getUnits().getSuccOf(u);
      }
    }
    throw new AssertionError("No result in " + b);
  }

  private static boolean holds(ConditionExpr condition, long argument) {
    int c = Long.compare(value(condition.getOp1(), argument), value(condition.getOp2(), argument));
    if (condition instanceof EqExpr) {
      return c == 0;
    } else if (condition instanceof NeExpr) {
      return c != 0;
    } else if (condition instanceof LtExpr) {
      return c < 0;
    } else if (condition instanceof LeExpr) {
      return c <= 0;
    } else if (condition instanceof GtExpr) {
      return c > 0;
    }
    return c >= 0;
  }

  private static long value(Value v, long argument) {
    if (v instanceof IntConstant) {
      return ((IntConstant) v).value;
    }
    return v instanceof LongConstant ? ((LongConstant) v).value : argument;
  }

  /**
   * Checks the results for pairs of argument and expected result.
   */
  private static JimpleBody assertResults(String method, long... argumentsAndResults) {
    JimpleBody b = body(testClass("Switches"), method, 1);
    for (int i = 0; i < argumentsAndResults.length; i += 2) {
      assertEquals(method + "(" + argumentsAndResults[i] + ") in " + b, argumentsAndResults[i + 1],
          run(b, argumentsAndResults[i]));
    }
    return b;
  }

  @Test
  public void gapsBelongToDefaultTarget() {
    JimpleBody b = assertResults("Gaps", 1, 10, 2, 0, 3, 30, 1000, 40, 999, 0, -1, 0);
    assertEquals("[1, 3, 1000]", assertUnit(b, LookupSwitchStmt.class).getLookupValues().toString());
  }

  @Test(timeout = 60000)
  public void largeRangeIsNotExpanded() {
    JimpleBody b = assertResults("Ranges", 5, 1, 99, 0, 100, 2, 1000000000, 2, 1000000001, 0, 1000000005, 3,
        Integer.MIN_VALUE, 0, Integer.MAX_VALUE, 0);
    assertTrue("The bounds of the range must be compared", b.getUnits().size() < 20);
  }

  @Test
  public void signedLimits() {
    assertResults("SignedLimits", Integer.MIN_VALUE, 1, Integer.MIN_VALUE + 1, 0, Integer.MAX_VALUE, 2,
        Integer.MAX_VALUE - 1, 0, -1, 3, 0, 0, 999, 0, 1000, 4, 1255, 4, 1256, 0, 1999, 0, 2000, 5, 2256, 5, 2257, 0);
  }

  @Test
  public void unsignedKeys() {
    assertResults("UnsignedKeys", 0, 1, 1, 0, 77, 5, 1000, 6, 5000, 7, 0x7FFFFFFF, 2, 0x7FFFFFFE, 0, (int) 0x80000000L, 3,
        (int) 0x80000001L, 0, -1, 4, -2, 0);
  }

  @Test
  public void longKeysAreNotTruncated() {
    assertResults("LongKeys", 1, 1, 10000000000L, 2, 20000000000L, 3, 30000000000L, 4, 4294967297L, 0, -1, 0);
    assertResults("UnsignedLongKeys", 1, 1, 4294967297L, 2, Long.MIN_VALUE, 3, Long.MIN_VALUE + 1, 0, Long.MAX_VALUE, 0, -1,
        4, -2, 0, 20000000000L, 5, 30000000000L, 6, 40000000000L, 7);
  }

  @Test(timeout = 60000)
  public void stringHashesKeepAllCases() {
    JimpleBody b = body(testClass("Switches"), "Strings", 1);

    LookupSwitchStmt s = assertUnit(b, LookupSwitchStmt.class);
    List<IntConstant> keys = s.getLookupValues();
    assertEquals(9, keys.size());
    for (int i = 1; i <= 9; i++) {
      assertJimple(b, "return " + i);
    }
  }
}
