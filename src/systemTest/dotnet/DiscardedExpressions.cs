namespace Soot.SystemTest.Dotnet
{
    /// <summary>
    /// Expressions that are only evaluated for their side effects.
    /// </summary>
    public class DiscardedExpressions
    {
        public static int Static;
        public int Instance;

        public DiscardedExpressions()
        {
        }

        public DiscardedExpressions(int value)
        {
            Static = value;
        }

        public static void Constructor()
        {
            new DiscardedExpressions(1);
            Static = 2;
        }

        public static void InstanceField(DiscardedExpressions o)
        {
            _ = o.Instance;
            Static = 2;
        }

        public static void CheckedArithmetic(int a, int b)
        {
            _ = checked(a + b);
            _ = checked(a - b);
            _ = checked(a * b);
            Static = 2;
        }

        public static void CheckedConversion(long value)
        {
            _ = checked((int)value);
            Static = 2;
        }

        public static void UncheckedArithmetic(int a, int b)
        {
            _ = unchecked(a + b);
            Static = 2;
        }

        public static void InHandler(DiscardedExpressions o)
        {
            try
            {
                Static = 1;
            }
            catch (System.Exception)
            {
                new DiscardedExpressions(3);
            }
        }
    }
}
