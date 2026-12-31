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

using System;
using System.Collections.Generic;
using System.Linq;
using ICSharpCode.Decompiler.IL;
using ICSharpCode.Decompiler.Util;

namespace Soot.Dotnet.Decompiler.ProtoConverter
{
    /// <summary>
    ///     Maps the labels of a switch instruction to the values its key can actually have
    /// </summary>
    public static class SwitchLabels
    {
        private const long KeyCount = 1L << 32;

        private static readonly LongSet IntValues = new(LongInterval.Inclusive(int.MinValue, int.MaxValue));

        /// <summary>
        ///     Restricts the labels of all sections to the values of the key.
        ///     ILSpy extends 32 bit keys to 64 bit with their sign, even if the type of the key is unsigned. Thus, the
        ///     labels of the sections cover all 64 bit values, and only the ones in the range of int belong to a key.
        ///     Bounded intervals can exceed that range nevertheless: if the compiler subtracts an offset from the key
        ///     to use a jump table, ILSpy adds it to the labels without the 32 bit overflow. These labels are wrapped
        ///     around. They take precedence over the unbounded intervals, which cover the same keys only because they
        ///     are the complement of the not yet wrapped labels.
        /// </summary>
        /// <param name="sections">disjoint labels of each section</param>
        /// <param name="keyType">stack type of the key</param>
        /// <returns>disjoint labels of each section, in the same order; they can be empty</returns>
        public static IReadOnlyList<LongSet> Normalize(IReadOnlyList<LongSet> sections, StackType keyType)
        {
            if (keyType != StackType.I4)
                return sections;

            var result = sections.Select(labels => Bounded(labels).IntersectWith(IntValues)).ToArray();
            var assigned = Union(result);
            Assign(labels => Wrap(Bounded(labels)));
            Assign(labels => labels.IntersectWith(IntValues));
            return result;

            // adds the keys that do not belong to any section yet
            void Assign(Func<LongSet, LongSet> keys)
            {
                for (var i = 0; i < result.Length; i++)
                {
                    var added = keys(sections[i]).ExceptWith(assigned);
                    result[i] = result[i].UnionWith(added);
                    assigned = assigned.UnionWith(added);
                }
            }
        }

        private static LongSet Bounded(LongSet labels)
        {
            return new LongSet(labels.Intervals.Where(i =>
                i.Start != long.MinValue && i.InclusiveEnd != long.MaxValue));
        }

        private static LongSet Wrap(LongSet labels)
        {
            var above = new LongSet(LongInterval.Inclusive(int.MaxValue + 1L, int.MaxValue + KeyCount));
            var below = new LongSet(LongInterval.Inclusive(int.MinValue - KeyCount, int.MinValue - 1L));
            return labels.IntersectWith(above).AddOffset(-KeyCount)
                .UnionWith(labels.IntersectWith(below).AddOffset(KeyCount));
        }

        private static LongSet Union(IEnumerable<LongSet> sets)
        {
            return sets.Aggregate(LongSet.Empty, (a, b) => a.UnionWith(b));
        }
    }
}
