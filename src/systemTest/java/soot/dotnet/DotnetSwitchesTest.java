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

import org.junit.Test;

import soot.Unit;
import soot.jimple.ConditionExpr;
import soot.jimple.IfStmt;
import soot.jimple.IntConstant;
import soot.jimple.JimpleBody;
import soot.jimple.LookupSwitchStmt;
import soot.jimple.ReturnStmt;
import soot.options.Options;

/**
 * Switches over sparse and large sets of keys.
 */
public class DotnetSwitchesTest extends AbstractDotnetTestingFramework {

  private static int returnedConstant(Unit target) {
    return ((IntConstant) ((ReturnStmt) target).getOp()).value;
  }

  @Test
  public void gapsBelongToDefaultTarget() {
    LookupSwitchStmt s = assertUnit(body(testClass("Switches"), "Gaps", 1), LookupSwitchStmt.class);

    assertEquals("[1, 3, 1000]", s.getLookupValues().toString());
    assertEquals(10, returnedConstant(s.getTargetForValue(1)));
    assertEquals(0, returnedConstant(s.getTargetForValue(2)));
    assertEquals(30, returnedConstant(s.getTargetForValue(3)));
    assertEquals(40, returnedConstant(s.getTargetForValue(1000)));
  }

  @Test(timeout = 60000)
  public void largeRangeIsNotExpanded() {
    JimpleBody b = body(testClass("Switches"), "Ranges", 1);

    assertTrue("The bounds of the range must be compared", b.getUnits().size() < 20);
    assertJimple(b, "1000000000");
  }

  @Test
  public void longKeysAreNotTruncated() {
    JimpleBody b = body(testClass("Switches"), "LongKeys", 1);

    for (String key : new String[] { "1L", "10000000000L", "20000000000L", "30000000000L" }) {
      assertTrue("Missing comparison with " + key, b.getUnits().stream().filter(u -> u instanceof IfStmt)
          .anyMatch(u -> ((ConditionExpr) ((IfStmt) u).getCondition()).getOp2().toString().equals(key)));
    }
  }

  @Test(timeout = 60000)
  public void stringHashesKeepAllCases() {
    // locals of unsigned types are rejected by the validator
    Options.v().set_validate(false);
    JimpleBody b = body(testClass("Switches"), "Strings", 1);

    LookupSwitchStmt s = assertUnit(b, LookupSwitchStmt.class);
    List<IntConstant> keys = s.getLookupValues();
    assertEquals(9, keys.size());
    for (int i = 1; i <= 9; i++) {
      assertJimple(b, "return " + i);
    }
  }
}
