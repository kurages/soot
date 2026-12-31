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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import soot.SootMethod;
import soot.Unit;
import soot.jimple.ArrayRef;
import soot.jimple.AssignStmt;
import soot.jimple.IdentityStmt;
import soot.jimple.InstanceFieldRef;
import soot.jimple.JimpleBody;
import soot.jimple.ReturnStmt;
import soot.jimple.Stmt;
import soot.jimple.ThrowStmt;
import soot.options.Options;
import soot.tagkit.LineNumberTag;
import soot.tagkit.SourceFileLineNumberTag;
import soot.tagkit.SourceFileTag;

/**
 * Source locations from portable PDB files.
 */
public class DotnetLineNumbersTest extends AbstractDotnetTestingFramework {

  @Before
  public void keepLineNumbers() {
    Options.v().set_keep_line_number(true);
    Options.v().set_ignore_methodsource_error(false);
  }

  private static Unit assignment(JimpleBody b, int value) {
    for (Unit u : b.getUnits()) {
      if (u instanceof AssignStmt && u.toString().endsWith("Field> = " + value)) {
        return u;
      }
    }
    throw new AssertionError("Missing assignment of " + value + " in " + b);
  }

  @Test
  public void statementsHaveTheirSourceLine() {
    JimpleBody b = body(testClass("Lines"), "Statements", 1);

    assertEquals(102, assignment(b, 1).getJavaSourceStartLineNumber());
    assertEquals(106, assignment(b, 2).getJavaSourceStartLineNumber());
    assertEquals(111, assignment(b, 3).getJavaSourceStartLineNumber());
    assertEquals(115, assignment(b, 4).getJavaSourceStartLineNumber());
    // depending on the compiler, the value is returned by the statement itself or by the closing brace
    int returnLine = assertUnit(b, ReturnStmt.class).getJavaSourceStartLineNumber();
    assertTrue("Unexpected line " + returnLine, returnLine == 200 || returnLine == 201);
  }

  @Test
  public void hiddenCodeHasNoLine() {
    JimpleBody b = body(testClass("Lines"), "Statements", 1);

    assertFalse(assignment(b, 5).hasTag(LineNumberTag.NAME));
  }

  @Test
  public void methodHasItsSourceFile() {
    SootMethod m = method(testClass("Lines"), "Statements", 1);
    body(m);

    String file = ((SourceFileTag) m.getTag(SourceFileTag.NAME)).getSourceFile();
    assertTrue("Unexpected file " + file, file.endsWith("Custom.cs"));
  }

  @Test
  public void linesAreOptional() {
    Options.v().set_keep_line_number(false);
    JimpleBody b = body(testClass("Lines"), "Statements", 1);

    assertFalse(assignment(b, 1).hasTag(LineNumberTag.NAME));
    assertFalse(b.getMethod().hasTag(SourceFileTag.NAME));
  }

  @Test
  public void nestedHiddenCodeHasNoLine() {
    JimpleBody b = body(testClass("Lines"), "NestedHidden", 1);

    assertEquals(304, assignment(b, 1).getJavaSourceStartLineNumber());
    assertFalse(assignment(b, 2).hasTag(LineNumberTag.NAME));
    assertFalse(assignment(b, 3).hasTag(LineNumberTag.NAME));
    assertEquals(330, assignment(b, 4).getJavaSourceStartLineNumber());
  }

  @Test
  public void codeAddedForTryBlocksHasNoLine() {
    JimpleBody b = body(testClass("Lines"), "Statements", 1);

    for (Unit u : b.getUnits()) {
      if (u instanceof IdentityStmt || u instanceof ThrowStmt) {
        assertFalse("Unexpected line at " + u, u.hasTag(LineNumberTag.NAME));
      }
    }
  }

  @Test
  public void statementsOfOtherFilesNameTheirFile() {
    JimpleBody b = body(testClass("Lines"), "SeveralFiles", 0);

    String file = ((SourceFileTag) b.getMethod().getTag(SourceFileTag.NAME)).getSourceFile();
    assertTrue("Unexpected file " + file, file.endsWith("Custom.cs"));

    assertFalse(assignment(b, 1).getTag(LineNumberTag.NAME) instanceof SourceFileLineNumberTag);
    SourceFileLineNumberTag other = (SourceFileLineNumberTag) assignment(b, 2).getTag(LineNumberTag.NAME);
    assertEquals(50, other.getLineNumber());
    assertTrue("Unexpected file " + other.getSourceFile(), other.getSourceFile().endsWith("Page.aspx"));
    assertEquals(410, assignment(b, 3).getJavaSourceStartLineNumber());
    assertFalse(assignment(b, 3).getTag(LineNumberTag.NAME) instanceof SourceFileLineNumberTag);
  }

  @Test
  public void arrayWritesHaveTheLineOfTheInitializer() {
    assertArrayWriteLines(body(testClass("Lines"), "ConstantArray", 0), 8, 502);
    assertArrayWriteLines(body(testClass("Lines"), "MovedArrayWrites", 0), 5, 607);
  }

  private static void assertArrayWriteLines(JimpleBody b, int count, int line) {
    int found = 0;
    for (Unit u : b.getUnits()) {
      if (u instanceof AssignStmt && ((AssignStmt) u).getLeftOp() instanceof ArrayRef) {
        assertEquals("Line of " + u, line, u.getJavaSourceStartLineNumber());
        found++;
      }
    }
    assertEquals(count, found);
  }

  @Test
  public void expressionsOverSeveralLinesHaveTheLineOfTheStatement() {
    JimpleBody b = body(testClass("Lines"), "MultipleLines", 1);

    for (Unit u : b.getUnits()) {
      if (((Stmt) u).containsInvokeExpr() || u.toString().contains(" + ")) {
        assertEquals("Line of " + u, 702, u.getJavaSourceStartLineNumber());
      }
    }
  }

  @Test
  public void referenceUpdatesHaveTheLineOfTheAssignment() {
    JimpleBody b = body(testClass("Lines"), "ByReference", 1);

    int found = 0;
    for (Unit u : b.getUnits()) {
      if (u instanceof AssignStmt && ((AssignStmt) u).getLeftOp() instanceof InstanceFieldRef) {
        assertEquals("Line of " + u, 802, u.getJavaSourceStartLineNumber());
        found++;
      }
    }
    assertEquals(1, found);
  }

  @Test
  public void debugSymbolsMayBeEmbedded() {
    SootMethod m = method(loadClass("Soot.SystemTest.Dotnet.Referenced.Registry"), "UseConstant", 0);

    assertEquals(20, assertUnit(body(m), ReturnStmt.class).getJavaSourceStartLineNumber());
    String file = ((SourceFileTag) m.getTag(SourceFileTag.NAME)).getSourceFile();
    assertTrue("Unexpected file " + file, file.endsWith("Referenced.cs"));
  }
}
