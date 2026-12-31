package soot.tagkit;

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

/**
 * Line number of a statement that comes from a different source file than the rest of its method, e.g. due to
 * <code>#line</code> in C# or <code>#ExternalSource</code> in VB.NET. The file of all other statements is given by the
 * {@link SourceFileTag} of the method.
 * <p>
 * The tag has the name of a {@link LineNumberTag}, so {@link Host#getJavaSourceStartLineNumber()} returns its line, but not
 * that the line is in another file. To locate a statement, get its {@link LineNumberTag#NAME} tag first: if it is a
 * {@link SourceFileLineNumberTag}, use {@link #getSourceFile()}, otherwise the {@link SourceFileTag} of the method.
 */
public class SourceFileLineNumberTag extends LineNumberTag {

  private final String sourceFile;

  public SourceFileLineNumberTag(String sourceFile, int line) {
    super(line);
    this.sourceFile = sourceFile;
  }

  public String getSourceFile() {
    return sourceFile;
  }
}
