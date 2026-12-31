namespace Soot.SystemTest.Dotnet
{
    /// <summary>
    /// Statements with known source lines.
    /// </summary>
    public class Lines
    {
        public static int Field;

#line 100 "Custom.cs"
        public static int Statements(int x)
        {
            Field = 1;

            if (x > 0)
            {
                Field = 2;
            }

            try
            {
                Field = 3;
            }
            catch (System.Exception)
            {
                Field = 4;
            }
#line hidden
            Field = 5;
#line 200 "Custom.cs"
            return x;
        }
#line default

#line 300 "Custom.cs"
        public static int NestedHidden(int x)
        {
            try
            {
                Field = 1;
#line hidden
                Field = 2;
#line 320 "Custom.cs"
                return x;
            }
            finally
            {
#line hidden
                Field = 3;
#line 330 "Custom.cs"
                Field = 4;
            }
        }

#line 400 "Custom.cs"
        public static void SeveralFiles()
        {
            Field = 1;
#line 50 "Page.aspx"
            Field = 2;
#line 410 "Custom.cs"
            Field = 3;
        }

#line 500 "Custom.cs"
        public static sbyte[] ConstantArray()
        {
            sbyte[] result = { 1, 2, 3, 4, 5, 6, 7, 8 };
            return result;
        }

#line 600 "Custom.cs"
        public static object[] MovedArrayWrites()
        {
            object a = new Lines();
            object b = new Lines();
            object c = new Lines();
            object d = new Lines();
            object e = new Lines();
            return new object[] { a, b, c, d, e };
        }

#line 700 "Custom.cs"
        public static int MultipleLines(int x)
        {
            Field =
                x +
                Statements(
                    x);
            return Field;
        }

#line 800 "Custom.cs"
        public static void ByReference(ref string x)
        {
            x = "a";
        }
#line default
    }
}
