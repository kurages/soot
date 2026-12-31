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
import soot.jimple.AssignStmt;
import soot.jimple.JimpleBody;
import soot.jimple.ReturnStmt;
import soot.options.Options;
import soot.tagkit.LineNumberTag;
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
  }
}
