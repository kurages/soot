namespace Soot.SystemTest.Dotnet
{
    /// <summary>
    /// Switches over sparse and large sets of keys.
    /// </summary>
    public class Switches
    {
        public static int UnsignedKeys(uint value)
        {
            switch (value)
            {
                case 0: return 1;
                case 0x7FFFFFFF: return 2;
                case 0x80000000: return 3;
                case 0xFFFFFFFF: return 4;
                case 77: return 5;
                case 1000: return 6;
                case 5000: return 7;
                default: return 0;
            }
        }

        /// <summary>
        /// The compiler subtracts the first key and uses a jump table.
        /// </summary>
        public static int UnsignedTable(uint value)
        {
            switch (value)
            {
                case 0x7FFFFFFE: return 1;
                case 0x7FFFFFFF: return 2;
                case 0x80000000: return 3;
                case 0x80000001: return 4;
                case 0x80000002: return 5;
                case 0x80000003: return 6;
                default: return 0;
            }
        }

        public enum LongEnum : long
        {
            One = 1,
            Large = 4294967297,
            Larger = 20000000000,
            Largest = 30000000000
        }

        public static int LongEnumKeys(LongEnum value)
        {
            switch (value)
            {
                case LongEnum.One: return 1;
                case LongEnum.Large: return 2;
                case LongEnum.Larger: return 3;
                case LongEnum.Largest: return 4;
                default: return 0;
            }
        }

        public static int UnsignedLongKeys(ulong value)
        {
            switch (value)
            {
                case 1: return 1;
                case 4294967297: return 2;
                case 0x8000000000000000: return 3;
                case 0xFFFFFFFFFFFFFFFF: return 4;
                case 20000000000: return 5;
                case 30000000000: return 6;
                case 40000000000: return 7;
                default: return 0;
            }
        }

        public static int SignedLimits(int value)
        {
            switch (value)
            {
                case int.MinValue: return 1;
                case int.MaxValue: return 2;
                case -1: return 3;
                case >= 1000 and <= 1255: return 4;
                case >= 2000 and <= 2256: return 5;
                default: return 0;
            }
        }

        public static int Ranges(int value)
        {
            switch (value)
            {
                case 5:
                    return 1;
                case >= 100 and <= 1000000000:
                    return 2;
                case 1000000005:
                    return 3;
                default:
                    return 0;
            }
        }

        public static int Gaps(int value)
        {
            switch (value)
            {
                case 1:
                    return 10;
                case 3:
                    return 30;
                case 1000:
                    return 40;
                default:
                    return 0;
            }
        }

        public static int LongKeys(long value)
        {
            switch (value)
            {
                case 1:
                    return 1;
                case 10000000000:
                    return 2;
                case 20000000000:
                    return 3;
                case 30000000000:
                    return 4;
                default:
                    return 0;
            }
        }

        public static int Strings(string value)
        {
            switch (value)
            {
                case "aa": return 1;
                case "ab": return 2;
                case "ac": return 3;
                case "ba": return 4;
                case "bb": return 5;
                case "bc": return 6;
                case "ca": return 7;
                case "cb": return 8;
                case "cc": return 9;
                default: return 0;
            }
        }
    }
}
