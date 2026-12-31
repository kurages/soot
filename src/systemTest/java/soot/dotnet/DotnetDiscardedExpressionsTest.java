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

import org.junit.Before;
import org.junit.Test;

import soot.SootClass;
import soot.Value;
import soot.jimple.AddExpr;
import soot.jimple.AssignStmt;
import soot.jimple.JimpleBody;
import soot.jimple.internal.JCheckedAddExpr;
import soot.jimple.internal.JCheckedCastExpr;
import soot.jimple.internal.JCheckedMulExpr;
import soot.jimple.internal.JCheckedSubExpr;
import soot.options.Options;

/**
 * Expressions that are only evaluated for their side effects.
 */
public class DotnetDiscardedExpressionsTest extends AbstractDotnetTestingFramework {

  @Before
  public void reportErrors() {
    // otherwise a failure would only result in a dummy body
    Options.v().set_ignore_methodsource_error(false);
  }

  private static SootClass discardedExpressions() {
    return testClass("DiscardedExpressions");
  }

  @Test
  public void constructorIsCalled() {
    JimpleBody b = body(discardedExpressions(), "Constructor", 0);
    assertJimple(b, "void <init>(int)>(1)");
    assertJimple(b, "Static> = 2");
  }

  @Test
  public void constructorInHandlerIsCalled() {
    assertJimple(body(discardedExpressions(), "InHandler", 1), "void <init>(int)>(3)");
  }

  @Test
  public void instanceFieldIsRead() {
    JimpleBody b = body(discardedExpressions(), "InstanceField", 1);
    assertJimple(b, "int Instance>");
    assertJimple(b, "Static> = 2");
  }

  @Test
  public void checkedArithmeticIsEvaluated() {
    // may throw an OverflowException
    JimpleBody b = body(discardedExpressions(), "CheckedArithmetic", 2);
    assertEquals(1, countAssignmentsOf(b, JCheckedAddExpr.class));
    assertEquals(1, countAssignmentsOf(b, JCheckedSubExpr.class));
    assertEquals(1, countAssignmentsOf(b, JCheckedMulExpr.class));
    assertJimple(b, "Static> = 2");
  }

  @Test
  public void checkedConversionIsEvaluated() {
    // may throw an OverflowException
    JimpleBody b = body(discardedExpressions(), "CheckedConversion", 1);
    assertEquals(1, countAssignmentsOf(b, JCheckedCastExpr.class));
    assertJimple(b, "Static> = 2");
  }

  @Test
  public void uncheckedArithmeticIsRemoved() {
    JimpleBody b = body(discardedExpressions(), "UncheckedArithmetic", 2);
    assertEquals(0, countAssignmentsOf(b, AddExpr.class));
    assertJimple(b, "Static> = 2");
  }

  private static long countAssignmentsOf(JimpleBody b, Class<? extends Value> type) {
    return b.getUnits().stream().filter(u -> u instanceof AssignStmt && type.isInstance(((AssignStmt) u).getRightOp()))
        .count();
  }
}
