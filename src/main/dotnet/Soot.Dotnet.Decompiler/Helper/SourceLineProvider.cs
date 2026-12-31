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
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Reflection.Metadata;
using System.Reflection.PortableExecutable;
using ICSharpCode.Decompiler.IL;
using NLog;
using Soot.Dotnet.Decompiler.Models.Protobuf;

namespace Soot.Dotnet.Decompiler.Helper
{
    /// <summary>
    ///     Reads the source locations of an assembly from its portable PDB, which is either embedded into the
    ///     assembly or stored next to it. The older Windows PDB format is not supported.
    ///     Missing or damaged debug symbols only result in missing locations.
    /// </summary>
    public class SourceLineProvider
    {
        private static readonly Logger Logger = LogManager.GetCurrentClassLogger();

        /// <summary>
        ///     Owns the memory _pdb points to. Both live as long as the parser of the assembly, no file is kept open.
        /// </summary>
        private readonly MetadataReaderProvider _pdbProvider;

        private readonly MetadataReader _pdb;

        public SourceLineProvider(string assemblyPath)
        {
            try
            {
                using var peReader = new PEReader(File.OpenRead(assemblyPath));
                if (peReader.TryOpenAssociatedPortablePdb(assemblyPath,
                        path => File.Exists(path) ? new MemoryStream(File.ReadAllBytes(path)) : null,
                        out _pdbProvider, out _))
                    _pdb = _pdbProvider.GetMetadataReader();
            }
            catch (Exception e)
            {
                Logger.Warn(e, "Could not read the debug symbols of " + assemblyPath);
            }
        }

        public MethodSourceLines GetMethod(MethodDefinitionHandle method)
        {
            if (_pdb == null || method.IsNil)
                return MethodSourceLines.None;

            try
            {
                var debugInformation = _pdb.GetMethodDebugInformation(method.ToDebugInformationHandle());
                if (debugInformation.SequencePointsBlob.IsNil)
                    return MethodSourceLines.None;

                var points = debugInformation.GetSequencePoints().OrderBy(p => p.Offset).ToList();
                var documents = points.Where(p => !p.IsHidden).Select(p => p.Document).Distinct().ToList();
                var files = documents.Select(d => _pdb.GetString(_pdb.GetDocument(d).Name)).ToList();
                return new MethodSourceLines(files, points.Select(p => (p.Offset, p.IsHidden
                    ? new IlSourceLocationMsg()
                    : new IlSourceLocationMsg { Line = p.StartLine, File = documents.IndexOf(p.Document) })).ToList());
            }
            catch (Exception e)
            {
                Logger.Warn(e, "Could not read the source lines of a method");
                return MethodSourceLines.None;
            }
        }
    }

    /// <summary>
    ///     Source locations of a single method
    /// </summary>
    public class MethodSourceLines
    {
        public static readonly MethodSourceLines None =
            new MethodSourceLines(new List<string>(), new List<(int, IlSourceLocationMsg)>());

        private readonly List<(int Offset, IlSourceLocationMsg Location)> _points;

        internal MethodSourceLines(IReadOnlyList<string> files, List<(int, IlSourceLocationMsg)> points)
        {
            Files = files;
            _points = points;
        }

        /// <summary>
        ///     Paths of the source files as recorded by the compiler, in the order of the code
        /// </summary>
        public IReadOnlyList<string> Files { get; }

        /// <summary>
        ///     Location of the source statement the instruction belongs to
        /// </summary>
        /// <returns>the location, one without a line if the compiler hid the code, or null if it is unknown</returns>
        public IlSourceLocationMsg GetLocation(ILInstruction instruction)
        {
            if (_points.Count == 0)
                return null;

            // instructions that were created by a transformation have no range of their own; the operands only tell the
            // statement if they agree on it
            var candidates = RangedInstructions(instruction)
                .Select(i => _points.FindLastIndex(p => p.Offset <= i.StartILOffset))
                .Distinct().Take(2).ToList();
            return candidates.Count == 1 && candidates[0] >= 0 ? _points[candidates[0]].Location : null;
        }

        /// <summary>
        ///     The instruction itself or the closest operands with a range. Containers of other statements are left out,
        ///     as these statements have their own locations.
        /// </summary>
        private static IEnumerable<ILInstruction> RangedInstructions(ILInstruction instruction)
        {
            if (instruction is TryInstruction || instruction is BlockContainer || instruction is ILFunction ||
                instruction is Block { Kind: BlockKind.ControlFlow })
                return Enumerable.Empty<ILInstruction>();
            return instruction.ILRangeIsEmpty
                ? instruction.Children.SelectMany(RangedInstructions)
                : new[] { instruction };
        }
    }
}
