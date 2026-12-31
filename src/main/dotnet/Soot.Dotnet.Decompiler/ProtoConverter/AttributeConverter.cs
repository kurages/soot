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

using System.Collections;
using System.Linq;
using System.Reflection.Metadata;
using ICSharpCode.Decompiler.TypeSystem;
using Soot.Dotnet.Decompiler.Models.Protobuf;

namespace Soot.Dotnet.Decompiler.ProtoConverter
{
    public partial class ProtoConverter
    {
        /// <summary>
        ///     Convert attributes of types and methods (named, fixed) to proto message
        /// </summary>
        /// <param name="attribute"></param>
        /// <returns></returns>
        private AttributeDefinition ToAttributeDefinition(IAttribute attribute)
        {
            var a = new AttributeDefinition
            {
                AttributeType = ToTypeDefinitionMessage(attribute.AttributeType)
            };
            if (attribute.Constructor != null)
                a.Constructor = attribute.Constructor.Name;
            foreach (var fixedArgument in attribute.FixedArguments)
                a.FixedArguments.Add(ToAttributeArgumentDefinition(fixedArgument));
            foreach (var namedArguments in attribute.NamedArguments)
                a.FixedArguments.Add(ToAttributeArgumentDefinition(namedArguments));
            return a;
        }

        private AttributeArgumentDefinition ToAttributeArgumentDefinition(CustomAttributeTypedArgument<IType> argument)
        {
            return ToAttributeArgumentDefinition(argument.Type, argument.Value);
        }

        private AttributeArgumentDefinition ToAttributeArgumentDefinition(
            CustomAttributeNamedArgument<IType> argument)
        {
            return ToAttributeArgumentDefinition(argument.Type, argument.Value, argument.Name);
        }

        private AttributeArgumentDefinition ToAttributeArgumentDefinition(IType type, object value, string name = null)
        {
            var aad = new AttributeArgumentDefinition
            {
                Type = ToTypeDefinitionMessage(type),
                Name = name ?? ""
            };

            if (value != null && type.Kind == TypeKind.Enum)
            {
                aad.ValueString.Add(ToEnumConstantName(type, value));
                return aad;
            }

            switch (value)
            {
                case IList valArr:
                    foreach (var element in valArr)
                    {
                        // the elements of an array argument are typed arguments themselves
                        var typed = element as CustomAttributeTypedArgument<IType>?;
                        var elementValue = typed.HasValue ? typed.Value.Value : element;
                        if (elementValue != null && typed?.Type.Kind == TypeKind.Enum)
                        {
                            aad.ValueString.Add(ToEnumConstantName(typed.Value.Type, elementValue));
                            continue;
                        }

                        switch (elementValue)
                        {
                            case string v:
                                aad.ValueString.Add(v);
                                break;
                            case int v:
                                aad.ValueInt32.Add(v);
                                break;
                            case uint v:
                                aad.ValueInt32.Add((int)v);
                                break;
                            case bool v:
                                aad.ValueInt32.Add(v ? 1 : 0);
                                break;
                            case byte v:
                                aad.ValueInt32.Add(v);
                                break;
                            case sbyte v:
                                aad.ValueInt32.Add(v);
                                break;
                            case char v:
                                aad.ValueInt32.Add(v);
                                break;
                            case double v:
                                aad.ValueDouble.Add(v);
                                break;
                            case float v:
                                aad.ValueFloat.Add(v);
                                break;
                            case short v:
                                aad.ValueInt32.Add(v);
                                break;
                            case ushort v:
                                aad.ValueInt32.Add(v);
                                break;
                            case long v:
                                aad.ValueInt64.Add(v);
                                break;
                            case ulong v:
                                aad.ValueInt64.Add((long)v);
                                break;
                            case null:
                                aad.ValueString.Add("");
                                break;
                            case var v:
                                // object
                                // System.Type
                                aad.ValueString.Add(v.ToString());
                                break;
                        }
                    }

                    break;
                case string v:
                    aad.ValueString.Add(v);
                    break;
                case int v:
                    aad.ValueInt32.Add(v);
                    break;
                case uint v:
                    aad.ValueInt32.Add((int)v);
                    break;
                case bool v:
                    aad.ValueInt32.Add(v ? 1 : 0);
                    break;
                case byte v:
                    aad.ValueInt32.Add(v);
                    break;
                case sbyte v:
                    aad.ValueInt32.Add(v);
                    break;
                case char v:
                    aad.ValueInt32.Add(v);
                    break;
                case double v:
                    aad.ValueDouble.Add(v);
                    break;
                case float v:
                    aad.ValueFloat.Add(v);
                    break;
                case short v:
                    aad.ValueInt32.Add(v);
                    break;
                case ushort v:
                    aad.ValueInt32.Add(v);
                    break;
                case long v:
                    aad.ValueInt64.Add(v);
                    break;
                case ulong v:
                    aad.ValueInt64.Add((long)v);
                    break;
                default:
                    // object
                    // System.Type
                    // Enum
                    // empty
                    aad.ValueString.Add(value != null ? value.ToString() : "");
                    break;
            }

            return aad;
        }

        /// <summary>
        ///     Name of the enum constant with the given value. Values without a constant of their own, such as
        ///     combined flags, are represented by their decimal number. If several constants share the value, the
        ///     first one is used, since the metadata does not tell which one was written in the source.
        /// </summary>
        private static string ToEnumConstantName(IType enumType, object value)
        {
            // both values are boxed as the underlying type of the enum, so Equals neither truncates nor converts them
            var constant = enumType.GetDefinition()?.Fields
                .FirstOrDefault(f => f.IsConst && value.Equals(f.GetConstantValue()));
            return constant?.Name ??
                   System.Convert.ToString(value, System.Globalization.CultureInfo.InvariantCulture);
        }
    }
}