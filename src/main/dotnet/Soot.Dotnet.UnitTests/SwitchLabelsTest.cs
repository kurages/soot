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

using System.Linq;
using ICSharpCode.Decompiler.IL;
using ICSharpCode.Decompiler.Util;
using Soot.Dotnet.Decompiler.ProtoConverter;
using Xunit;

namespace Soot.Dotnet.UnitTests
{
    public class SwitchLabelsTest
    {
        private const long Min = long.MinValue;
        private const long Max = long.MaxValue;

        private static LongSet Set(params (long Start, long End)[] intervals)
        {
            return new LongSet(intervals.Select(i => LongInterval.Inclusive(i.Start, i.End)));
        }

        private static void AssertNormalized(LongSet[] sections, params LongSet[] expected)
        {
            var actual = SwitchLabels.Normalize(sections, StackType.I4);
            Assert.Equal(expected.Select(s => s.ToString()), actual.Select(s => s.ToString()));
        }

        [Fact]
        public void UnboundedIntervalsAreRestrictedToKeys()
        {
            // the negative values are the upper half of the unsigned ones
            AssertNormalized(new[] { Set((Min, -1)), Set((0, Max)) },
                Set((int.MinValue, -1)), Set((0, int.MaxValue)));
            AssertNormalized(new[] { Set((Min, 0)), Set((1, Max)) },
                Set((int.MinValue, 0)), Set((1, int.MaxValue)));
        }

        [Fact]
        public void LargeIntervalsOnOneSideOfTheSignAreKept()
        {
            AssertNormalized(new[] { Set((-2000000000, -5)), Set((Min, -2000000001), (-4, Max)) },
                Set((-2000000000, -5)), Set((int.MinValue, -2000000001), (-4, int.MaxValue)));
        }

        [Fact]
        public void IntervalsAcrossTheSignAreKept()
        {
            // unsigned: from 0xFFFFFF00 on or up to 255
            AssertNormalized(new[] { Set((-256, 255)), Set((Min, -257), (256, Max)) },
                Set((-256, 255)), Set((int.MinValue, -257), (256, int.MaxValue)));
        }

        [Fact]
        public void BoundedLabelsAreWrappedAround()
        {
            // unsigned: from 0x7FFFFFFE to 0x80000001 and from 0x80000002 to 0x80001000
            AssertNormalized(
                new[] { Set((0x7FFFFFFE, 0x80000001)), Set((0x80000002, 0x80001000)), Set((Min, 0x7FFFFFFD), (0x80001001, Max)) },
                Set((int.MinValue, int.MinValue + 1), (0x7FFFFFFE, 0x7FFFFFFF)),
                Set((int.MinValue + 2, int.MinValue + 0x1000)),
                Set((int.MinValue + 0x1001, 0x7FFFFFFD)));
            AssertNormalized(new[] { Set((int.MinValue - 2L, int.MinValue)), Set((Min, int.MinValue - 3L), (int.MinValue + 1L, Max)) },
                Set((int.MinValue, int.MinValue), (int.MaxValue - 1, int.MaxValue)),
                Set((int.MinValue + 1, int.MaxValue - 2)));
        }

        [Fact]
        public void UnreachableSectionsAreEmpty()
        {
            AssertNormalized(new[] { Set((int.MaxValue + 1L, Max)), Set((Min, int.MaxValue)) },
                LongSet.Empty, Set((int.MinValue, int.MaxValue)));
        }

        [Fact]
        public void WiderKeysAreNotChanged()
        {
            var sections = new[] { Set((Min, -1)), Set((4294967297, 4294967297)), Set((0, 4294967296), (4294967298, Max)) };
            Assert.Equal(sections.Select(s => s.ToString()),
                SwitchLabels.Normalize(sections, StackType.I8).Select(s => s.ToString()));
        }
    }
}
