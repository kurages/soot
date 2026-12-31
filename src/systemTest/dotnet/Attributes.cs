namespace Soot.SystemTest.Dotnet
{
    [System.Flags]
    public enum Options
    {
        None = 0,
        First = 1,
        Second = 2
    }

    [System.AttributeUsage(System.AttributeTargets.All)]
    public class SampleAttribute : System.Attribute
    {
        public System.DayOfWeek Day { get; set; }

        public Options Options { get; set; }

        public string[] Names { get; set; }
    }

    /// <summary>
    /// Attributes with enum and array arguments.
    /// </summary>
    [Sample(Day = System.DayOfWeek.Monday)]
    public class Attributes
    {
        [Sample(Options = Options.First | Options.Second)]
        public void CombinedFlags()
        {
        }

        [Sample(Names = new[] { "a", "b" })]
        public void Array()
        {
        }
    }
}
