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
    }
}
