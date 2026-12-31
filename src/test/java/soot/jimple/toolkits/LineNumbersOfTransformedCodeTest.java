package soot.jimple.toolkits;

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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

import soot.ArrayType;
import soot.G;
import soot.Local;
import soot.Modifier;
import soot.RefType;
import soot.Scene;
import soot.SootClass;
import soot.SootMethod;
import soot.Type;
import soot.Unit;
import soot.jimple.ArrayRef;
import soot.jimple.AssignStmt;
import soot.jimple.GotoStmt;
import soot.jimple.IntConstant;
import soot.jimple.Jimple;
import soot.jimple.JimpleBody;
import soot.jimple.toolkits.base.Aggregator;
import soot.jimple.toolkits.base.ArrayWriteAggregator;
import soot.jimple.toolkits.scalar.ConditionalBranchFolder;
import soot.options.Options;
import soot.tagkit.LineNumberTag;
import soot.tagkit.SourceLnPosTag;
import soot.tagkit.StringTag;
import soot.tagkit.Tag;

/**
 * Transformers that replace or move statements have to keep the line numbers.
 */
public class LineNumbersOfTransformedCodeTest {

  private Jimple j;
  private JimpleBody body;

  @Before
  public void initialize() {
    G.reset();
    j = Jimple.v();
    Options.v().set_allow_phantom_refs(true);
    Scene.v().loadNecessaryClasses();

    SootClass cl = new SootClass("TestClass", Modifier.PUBLIC);
    SootMethod method = new SootMethod("test", Collections.emptyList(), RefType.v("java.lang.Object"),
        Modifier.PUBLIC | Modifier.STATIC);
    cl.addMethod(method);
    body = j.newBody(method);
    method.setActiveBody(body);
  }

  private Local local(String name, Type type) {
    Local l = j.newLocal(name, type);
    body.getLocals().add(l);
    return l;
  }

  private <T extends Unit> T add(T unit, int line) {
    unit.addTag(new LineNumberTag(line));
    body.getUnits().add(unit);
    return unit;
  }

  @Test
  public void foldedBranch() {
    Local o = local("o", RefType.v("java.lang.Object"));
    Unit ret = j.newReturnStmt(o);
    add(j.newAssignStmt(o, j.newNewExpr(RefType.v("java.lang.Object"))), 1);
    add(j.newIfStmt(j.newEqExpr(IntConstant.v(1), IntConstant.v(1)), ret), 2);
    add(ret, 3);

    ConditionalBranchFolder.v().transform(body);

    Unit folded = body.getUnits().getSuccOf(body.getUnits().getFirst());
    assertTrue(folded instanceof GotoStmt);
    assertEquals(2, folded.getJavaSourceStartLineNumber());
  }

  @Test
  public void aggregatedCopy() {
    Local tmp = local("tmp", RefType.v("java.lang.Object"));
    Local o = local("o", RefType.v("java.lang.Object"));
    add(j.newAssignStmt(tmp, j.newNewExpr(RefType.v("java.lang.Object"))), 1);
    Unit copy = add(j.newAssignStmt(o, tmp), 2);
    add(j.newReturnStmt(o), 3);
    // The line must not be remembered from before the transformation.
    assertEquals(2, copy.getJavaSourceStartLineNumber());

    Aggregator.v().transform(body);

    assertEquals(2, body.getUnits().size());
    assertEquals(1, copy.getJavaSourceStartLineNumber());
    assertEquals(1, copy.getTags().size());
  }

  @Test
  public void aggregatedCopyKeepsOtherTags() {
    Local tmp = local("tmp", RefType.v("java.lang.Object"));
    Local o = local("o", RefType.v("java.lang.Object"));
    Unit computation = add(j.newAssignStmt(tmp, j.newNewExpr(RefType.v("java.lang.Object"))), 1);
    computation.addTag(new StringTag("computation"));
    Unit copy = add(j.newAssignStmt(o, tmp), 2);
    copy.addTag(new StringTag("copy 1"));
    copy.addTag(new StringTag("copy 2"));
    add(j.newReturnStmt(o), 3);

    Aggregator.v().transform(body);

    assertEquals(2, body.getUnits().size());
    assertEquals(1, copy.getJavaSourceStartLineNumber());
    List<String> strings = new ArrayList<>();
    for (Tag t : copy.getTags()) {
      if (t instanceof StringTag) {
        strings.add(((StringTag) t).getInfo());
      }
    }
    assertEquals(Arrays.asList("copy 1", "copy 2", "computation"), strings);
  }

  /** {@link SourceLnPosTag} takes precedence over {@link LineNumberTag}, so a stale one must not remain. */
  @Test
  public void aggregatedCopyWithDifferentPositionTags() {
    Local tmp = local("tmp", RefType.v("java.lang.Object"));
    Local o = local("o", RefType.v("java.lang.Object"));
    add(j.newAssignStmt(tmp, j.newNewExpr(RefType.v("java.lang.Object"))), 1);
    Unit copy = add(j.newAssignStmt(o, tmp), 2);
    copy.addTag(new SourceLnPosTag(2, 2, 5, 10));
    add(j.newReturnStmt(o), 3);
    assertEquals(2, copy.getJavaSourceStartLineNumber());

    Aggregator.v().transform(body);

    assertEquals(2, body.getUnits().size());
    assertEquals(1, copy.getJavaSourceStartLineNumber());
    assertFalse(copy.hasTag(SourceLnPosTag.NAME));
  }

  @Test
  public void aggregatedCopyOfComputationWithoutLine() {
    Local tmp = local("tmp", RefType.v("java.lang.Object"));
    Local o = local("o", RefType.v("java.lang.Object"));
    body.getUnits().add(j.newAssignStmt(tmp, j.newNewExpr(RefType.v("java.lang.Object"))));
    Unit copy = add(j.newAssignStmt(o, tmp), 2);
    add(j.newReturnStmt(o), 3);

    Aggregator.v().transform(body);

    assertEquals(2, body.getUnits().size());
    assertEquals(2, copy.getJavaSourceStartLineNumber());
  }

  @Test
  public void changedLineOfMethod() {
    SootMethod method = body.getMethod();
    add(j.newReturnStmt(IntConstant.v(0)), 5);
    assertEquals(4, method.getJavaSourceStartLineNumber());

    method.addTag(new LineNumberTag(3));
    assertEquals(3, method.getJavaSourceStartLineNumber());

    // The line found in the body stays known without the body.
    method.removeTag(LineNumberTag.NAME);
    method.releaseActiveBody();
    assertEquals(4, method.getJavaSourceStartLineNumber());
  }

  @Test
  public void movedArrayWrites() {
    RefType object = RefType.v("java.lang.Object");
    Local array = local("array", ArrayType.v(object, 1));
    List<Local> elements = new ArrayList<>();
    for (int i = 0; i <= ArrayWriteAggregator.MIN_ARRAY_SIZE; i++) {
      Local e = local("e" + i, object);
      add(j.newAssignStmt(e, j.newNewExpr(object)), 10 + i);
      elements.add(e);
    }
    add(j.newAssignStmt(array, j.newNewArrayExpr(object, IntConstant.v(elements.size()))), 20);
    for (int i = 0; i < elements.size(); i++) {
      add(j.newAssignStmt(j.newArrayRef(array, IntConstant.v(i)), elements.get(i)), 30 + i);
    }
    add(j.newReturnStmt(array), 40);
    List<Unit> before = new ArrayList<>(body.getUnits());

    ArrayWriteAggregator.v().transform(body);

    List<Unit> after = new ArrayList<>(body.getUnits());
    assertTrue("The writes were not moved", !before.equals(after));
    int writes = 0;
    for (Unit u : after) {
      assertTrue("No line at " + u, u.hasTag(LineNumberTag.NAME));
      if (u instanceof AssignStmt && ((AssignStmt) u).getLeftOp() instanceof ArrayRef) {
        int index = ((IntConstant) ((ArrayRef) ((AssignStmt) u).getLeftOp()).getIndex()).value;
        assertEquals(30 + index, u.getJavaSourceStartLineNumber());
        writes++;
      }
    }
    assertEquals(elements.size(), writes);
  }
}
