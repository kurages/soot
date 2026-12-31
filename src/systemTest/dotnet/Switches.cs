namespace Soot.SystemTest.Dotnet
{
    /// <summary>
    /// Switches over sparse and large sets of keys.
    /// </summary>
    public class Switches
    {
        // Same shape as the binary search over string hash codes that compilers generate.
        public static int BinarySearch(uint hash)
        {
            if (hash <= 2000000000u)
            {
                if (hash == 1000000000u)
                {
                    return 1;
                }

                if (hash == 2000000000u)
                {
                    return 2;
                }
            }
            else
            {
                if (hash == 3000000000u)
                {
                    return 3;
                }

                if (hash == 4000000000u)
                {
                    return 4;
                }
            }

            return 0;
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
