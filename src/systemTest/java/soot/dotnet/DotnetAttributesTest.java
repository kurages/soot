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

import java.io.PrintWriter;
import java.io.StringWriter;

import org.junit.Test;

import soot.Printer;
import soot.SootClass;
import soot.tagkit.AnnotationArrayElem;
import soot.tagkit.AnnotationElem;
import soot.tagkit.AnnotationEnumElem;
import soot.tagkit.AnnotationStringElem;
import soot.tagkit.AnnotationTag;
import soot.tagkit.Host;
import soot.tagkit.Tag;

/**
 * Translation of .NET attributes to annotations.
 */
public class DotnetAttributesTest extends AbstractDotnetTestingFramework {

  private static AnnotationElem sampleArgument(Host host) {
    for (Tag tag : host.getTags()) {
      if (tag instanceof AnnotationTag && ((AnnotationTag) tag).getType().equals(TEST_NAMESPACE + "SampleAttribute")) {
        return ((AnnotationTag) tag).getElems().iterator().next();
      }
    }
    throw new AssertionError("Missing attribute on " + host);
  }

  @Test
  public void enumArgumentKeepsConstantName() {
    AnnotationEnumElem elem = (AnnotationEnumElem) sampleArgument(testClass("Attributes"));

    assertEquals("Day", elem.getName());
    assertEquals("System.DayOfWeek", elem.getTypeName());
    assertEquals("Monday", elem.getConstantName());
  }

  @Test
  public void combinedFlagsKeepTheirValue() {
    AnnotationEnumElem elem = (AnnotationEnumElem) sampleArgument(method(testClass("Attributes"), "CombinedFlags", 0));

    assertEquals("3", elem.getConstantName());
  }

  @Test
  public void arrayArgumentKeepsElements() {
    AnnotationArrayElem elem = (AnnotationArrayElem) sampleArgument(method(testClass("Attributes"), "Array", 0));

    assertEquals(2, elem.getNumValues());
    assertEquals("a", ((AnnotationStringElem) elem.getValueAt(0)).getValue());
    assertEquals("b", ((AnnotationStringElem) elem.getValueAt(1)).getValue());
  }

  @Test
  public void classWithEnumArgumentCanBePrinted() {
    SootClass c = testClass("Attributes");
    StringWriter out = new StringWriter();
    Printer.v().printTo(c, new PrintWriter(out));

    assertTrue(out.toString(), out.toString().contains("Monday"));
  }
}
