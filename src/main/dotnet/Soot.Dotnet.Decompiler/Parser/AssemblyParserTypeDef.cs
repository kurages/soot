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
using System.Linq;
using System.Reflection.Metadata;
using Google.Protobuf;
using ICSharpCode.Decompiler.TypeSystem;
using Soot.Dotnet.Decompiler.Helper;
using Soot.Dotnet.Decompiler.Models.Cli;
using Soot.Dotnet.Decompiler.Models.Protobuf;

namespace Soot.Dotnet.Decompiler.Parser
{
    public partial class AssemblyParser
    {
        public CliByteArray GetTypeDefinition(string typeReflectionName)
        {
            var returnValue = new CliByteArray();
            var protoConverter = new ProtoConverter.ProtoConverter();

            var type = GetType(typeReflectionName);
            var typeDefinitionMessage = protoConverter.ToTypeDefinitionMessage(type, true);

            var protoArray = typeDefinitionMessage.ToByteArray();
            returnValue.SetArray(protoArray);
            return returnValue;
        }

        /// <summary>
        ///     Get all Types of a given assembly
        /// </summary>
        /// <returns></returns>
        public CliByteArray GetAllTypeDefinitions()
        {
            var returnValue = new CliByteArray();
            var aacMessage = new AssemblyAllTypes();

            try
            {
                var protoConverter = new ProtoConverter.ProtoConverter();
                foreach (var type in Decompiler.TypeSystem.MainModule.TypeDefinitions)
                {
                    if (type.Name.Equals("<Module>"))
                        continue;

                    aacMessage.ListOfTypes.Add(protoConverter.ToTypeDefinitionMessage(type, true));
                }
                // TODO add support for multi assembly with .netmodule files, after editing ILSpy API

                // Add the types this module references. Reading the TypeRef table is enough and much cheaper than
                // walking the definitions of every loaded module: the references are exactly the ones the assembly
                // needs, while the definition tables of all referenced assemblies contain everything they declare.
                MetadataReader metadata = Decompiler.TypeSystem.MainModule.MetadataFile.Metadata;
                foreach (TypeReferenceHandle handle in metadata.TypeReferences)
                {
                    aacMessage.AllReferencedModuleTypes.Add(
                        DefinitionUtils.ConvertCilToJvmNaming(GetTypeReferenceName(metadata, handle)));
                }

                var protoArray = aacMessage.ToByteArray();
                returnValue.SetArray(protoArray);
            }
            catch (Exception e)
            {
                Logger.Error(e);
            }

            return returnValue;
        }

        /// <summary>
        ///     Fully qualified name of a type reference, with nested types separated by `+`. Nested types are
        ///     stored as a separate TypeRef row without a namespace, linked through the resolution scope.
        /// </summary>
        private static string GetTypeReferenceName(MetadataReader metadata, TypeReferenceHandle handle)
        {
            TypeReference typeReference = metadata.GetTypeReference(handle);
            string name = metadata.GetString(typeReference.Name);
            if (typeReference.ResolutionScope.Kind == HandleKind.TypeReference)
                return GetTypeReferenceName(metadata, (TypeReferenceHandle)typeReference.ResolutionScope) + "+" + name;
            string @namespace = metadata.GetString(typeReference.Namespace);
            return @namespace.Length == 0 ? name : @namespace + "." + name;
        }

        private ITypeDefinition GetType(string typeReflectionName)
        {
            // The conversion to JVM names is not reversible: `$` is a legal character in CIL names (e.g. the closure and
            // state machine classes of the Visual Basic compiler), so the names are compared in their JVM form.
            var jvmName = DefinitionUtils.ConvertCilToJvmNaming(typeReflectionName);

            var candidates = Decompiler.TypeSystem.MainModule.TypeDefinitions
                .Where(x => DefinitionUtils.ConvertCilToJvmNaming(x.ReflectionName).Equals(jvmName)).ToList();
            // `A+B` and `A$B` share the JVM name `A$B`. Report it instead of returning the members of an arbitrary one.
            if (candidates.Count > 1)
                throw new Exception("Given type " + typeReflectionName + " is ambiguous in the assembly: " +
                                    AssemblyFileAbsolutePath + "! Candidates: " +
                                    string.Join(", ", candidates.Select(x => x.ReflectionName)));

            var type = candidates.FirstOrDefault();
            if (type == null) {
                string found = "";
                foreach (var s in Decompiler.TypeSystem.MainModule.TypeDefinitions)
                    found += s.ReflectionName + "\n";
                throw new Exception("Given type " + typeReflectionName + " does not exist in the assembly: " +
                                    AssemblyFileAbsolutePath + "!\nFound: " + found);
            }
            return type;
        }
    }
}