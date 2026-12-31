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

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.File;

import org.junit.Before;
import org.junit.Test;

import soot.dotnet.members.DotnetEvent.EventDirective;
import soot.dotnet.proto.ProtoIlInstructions.IlFunctionMsg;

/**
 * Lookup of types whose CIL name contains a dollar sign, which is also the separator of nested types in Soot. The names are
 * not valid in C# or Visual Basic, so the analyzed assembly is written in CIL.
 */
public class DotnetTypeNamesTest extends AbstractDotnetTestingFramework {

  private static final String IL_ASSEMBLY
      = TARGETS_DIR + File.separator + "il" + File.separator + "Soot.SystemTest.Dotnet.IntermediateLanguage.dll";
  private static final String IL_NAMESPACE = TEST_NAMESPACE + "IntermediateLanguage.";
  private static final String UNIQUE = IL_NAMESPACE + "Dollar$Name";
  private static final String AMBIGUOUS = IL_NAMESPACE + "Outer$Inner";

  private AssemblyFile assembly;

  @Before
  public void openAssembly() {
    assembly = new AssemblyFile(IL_ASSEMBLY);
    assertNotNull("Types must be read", assembly.getAllTypes());
  }

  @Test
  public void uniqueNameIsResolved() {
    assertNotNull(assembly.getTypeDefinition(UNIQUE));

    IlFunctionMsg getter = assembly.getMethodBodyOfProperty(UNIQUE, "Value", false);
    assertNotNull("The property body must be read", getter);
    assertTrue("The getter must return its constant, got: " + getter, getter.toString().contains("1111"));

    IlFunctionMsg add = assembly.getMethodBodyOfEvent(UNIQUE, "Changed", EventDirective.ADD);
    assertNotNull("The event body must be read", add);
    assertTrue("The accessor must store the handler, got: " + add, add.toString().contains("\"_changed\""));
  }

  @Test
  public void ambiguousTypeDefinitionIsRejected() {
    IllegalStateException e = assertThrows(IllegalStateException.class, () -> assembly.getTypeDefinition(AMBIGUOUS));
    assertTrue("The reason must name the type, got: " + e.getMessage(), e.getMessage().contains(AMBIGUOUS));
    assertNotNull("Other types must stay available", assembly.getTypeDefinition(IL_NAMESPACE + "Outer"));
  }

  @Test
  public void ambiguousBodiesAreNotGuessed() {
    assertNull(assembly.getMethodBodyOfProperty(AMBIGUOUS, "Value", false));
    assertNull(assembly.getMethodBodyOfEvent(AMBIGUOUS, "Changed", EventDirective.ADD));
  }
}
