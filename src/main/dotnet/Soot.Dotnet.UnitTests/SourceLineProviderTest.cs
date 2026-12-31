/*-
 * #%L
 * Soot - a J*va Optimization Framework
 * %%
 * Copyright (C) 2021 Thomas Schmeiduch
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

using System;
using System.IO;
using System.Linq;
using Soot.Dotnet.Decompiler.Models.Protobuf;
using Soot.Dotnet.Decompiler.Parser;
using Xunit;

namespace Soot.Dotnet.UnitTests
{
    /// <summary>
    ///     The debug symbols are optional: whatever is wrong with them, the bodies must still be available.
    /// </summary>
    public class SourceLineProviderTest : IDisposable
    {
        private const string TypeName = "Soot.Dotnet.TestSnippets.Standards";

        private readonly string _directory = Directory.CreateTempSubdirectory("soot-dotnet-pdb").FullName;

        private string AssemblyPath => Path.Combine(_directory, "Soot.Dotnet.TestSnippets.dll");

        private string PdbPath => Path.ChangeExtension(AssemblyPath, ".pdb");

        public SourceLineProviderTest()
        {
            File.Copy(TestClass.PathTestSnippetDll, AssemblyPath);
        }

        public void Dispose()
        {
            Directory.Delete(_directory, true);
        }

        /// <summary>
        ///     Returns the bodies of all methods of the test type and checks that none of them failed.
        /// </summary>
        private IlFunctionMsg[] Bodies(bool sourceLocations)
        {
            var parser = new AssemblyParser(AssemblyPath);
            var type = AssemblyAllTypes.Parser.ParseFrom(parser.GetAllTypeDefinitions().GetArray())
                .ListOfTypes.Single(t => t.Fullname == TypeName);
            var bodies = type.Methods.Where(m => m.HasBody)
                .Select(m => IlFunctionMsg.Parser.ParseFrom(parser
                    .GetMethodBody(TypeName, m.Name, m.PeToken, sourceLocations).GetArray()))
                .ToArray();
            Assert.NotEmpty(bodies);
            Assert.All(bodies, b => Assert.Equal("", b.Error));
            Assert.All(bodies, b => Assert.NotEmpty(b.Body.Blocks));
            return bodies;
        }

        private static bool HasLocations(IlFunctionMsg body)
        {
            return body.SourceFiles.Count > 0 ||
                   body.Body.Blocks.Any(b => b.ListOfIlInstructions.Any(i => i.SourceLocation != null));
        }

        [Fact]
        public void LocationsAreReadFromPdb()
        {
            File.Copy(Path.ChangeExtension(TestClass.PathTestSnippetDll, ".pdb"), PdbPath);

            Assert.Contains(Bodies(true), HasLocations);
        }

        [Fact]
        public void LocationsAreOptional()
        {
            File.Copy(Path.ChangeExtension(TestClass.PathTestSnippetDll, ".pdb"), PdbPath);

            Assert.DoesNotContain(Bodies(false), HasLocations);
        }

        [Fact]
        public void PdbMayBeMissing()
        {
            Assert.DoesNotContain(Bodies(true), HasLocations);
        }

        [Fact]
        public void PdbMayBeUnreadable()
        {
            File.WriteAllText(PdbPath, "This is not a PDB file");

            Assert.DoesNotContain(Bodies(true), HasLocations);
        }

        [Theory]
        [InlineData(0.25)]
        [InlineData(0.5)]
        [InlineData(0.75)]
        public void PdbMayBeDamaged(double position)
        {
            var content = File.ReadAllBytes(Path.ChangeExtension(TestClass.PathTestSnippetDll, ".pdb"));
            Array.Fill(content, (byte)0xFF, (int)(content.Length * position),
                content.Length - (int)(content.Length * position));
            File.WriteAllBytes(PdbPath, content);

            Bodies(true);
        }

        [Fact]
        public void PdbMayBeTruncated()
        {
            var content = File.ReadAllBytes(Path.ChangeExtension(TestClass.PathTestSnippetDll, ".pdb"));
            File.WriteAllBytes(PdbPath, content.Take(content.Length / 2).ToArray());

            Bodies(true);
        }
    }
}
