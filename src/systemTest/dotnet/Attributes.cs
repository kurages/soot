namespace Soot.SystemTest.Dotnet
{
    [System.Flags]
    public enum Options
    {
        None = 0,
        First = 1,
        Second = 2
    }

    public enum SByteEnum : sbyte
    {
        Zero = 0,
        Limit = sbyte.MinValue
    }

    public enum ByteEnum : byte
    {
        Zero = 0,
        Limit = byte.MaxValue
    }

    public enum Int16Enum : short
    {
        Zero = 0,
        Limit = short.MinValue
    }

    public enum UInt16Enum : ushort
    {
        Zero = 0,
        Limit = ushort.MaxValue
    }

    public enum Int32Enum : int
    {
        Zero = 0,
        Limit = int.MinValue
    }

    public enum UInt32Enum : uint
    {
        Zero = 0,
        Limit = uint.MaxValue
    }

    public enum Int64Enum : long
    {
        Zero = 0,
        Limit = long.MinValue
    }

    public enum UInt64Enum : ulong
    {
        Zero = 0,
        Limit = ulong.MaxValue
    }

    [System.AttributeUsage(System.AttributeTargets.All)]
    public class SampleAttribute : System.Attribute
    {
        public System.DayOfWeek Day { get; set; }

        public Options Options { get; set; }

        public string[] Names { get; set; }

        public System.DayOfWeek[] Days { get; set; }

        public UInt64Enum[] Unsigned { get; set; }

        public SByteEnum SByte { get; set; }

        public ByteEnum Byte { get; set; }

        public Int16Enum Int16 { get; set; }

        public UInt16Enum UInt16 { get; set; }

        public Int32Enum Int32 { get; set; }

        public UInt32Enum UInt32 { get; set; }

        public Int64Enum Int64 { get; set; }

        public UInt64Enum UInt64 { get; set; }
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

        [Sample(Days = new[] { System.DayOfWeek.Monday, (System.DayOfWeek)42 })]
        public void EnumArray()
        {
        }

        [Sample(Unsigned = new[] { UInt64Enum.Limit, (UInt64Enum)18446744073709551614 })]
        public void UnsignedEnumArray()
        {
        }

        [Sample(Days = new System.DayOfWeek[0])]
        public void EmptyEnumArray()
        {
        }

        [Sample(SByte = SByteEnum.Limit)]
        public void SByteConstant()
        {
        }

        [Sample(SByte = (SByteEnum)(-2))]
        public void SByteNumber()
        {
        }

        [Sample(Byte = ByteEnum.Limit)]
        public void ByteConstant()
        {
        }

        [Sample(Byte = (ByteEnum)(254))]
        public void ByteNumber()
        {
        }

        [Sample(Int16 = Int16Enum.Limit)]
        public void Int16Constant()
        {
        }

        [Sample(Int16 = (Int16Enum)(-2))]
        public void Int16Number()
        {
        }

        [Sample(UInt16 = UInt16Enum.Limit)]
        public void UInt16Constant()
        {
        }

        [Sample(UInt16 = (UInt16Enum)(65534))]
        public void UInt16Number()
        {
        }

        [Sample(Int32 = Int32Enum.Limit)]
        public void Int32Constant()
        {
        }

        [Sample(Int32 = (Int32Enum)(-2))]
        public void Int32Number()
        {
        }

        [Sample(UInt32 = UInt32Enum.Limit)]
        public void UInt32Constant()
        {
        }

        [Sample(UInt32 = (UInt32Enum)(4294967294))]
        public void UInt32Number()
        {
        }

        [Sample(Int64 = Int64Enum.Limit)]
        public void Int64Constant()
        {
        }

        [Sample(Int64 = (Int64Enum)(4294967297))]
        public void Int64Number()
        {
        }

        [Sample(UInt64 = UInt64Enum.Limit)]
        public void UInt64Constant()
        {
        }

        [Sample(UInt64 = (UInt64Enum)(18446744073709551614))]
        public void UInt64Number()
        {
        }
    }
}
