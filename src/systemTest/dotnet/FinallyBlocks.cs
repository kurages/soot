namespace Soot.SystemTest.Dotnet
{
    /// <summary>
    /// All ways to leave a try block with a finally block. The order of the logged letters is checked.
    /// </summary>
    public class FinallyBlocks
    {
        public static void Log(string s)
        {
        }

        public static void FallThrough(int x)
        {
            try
            {
                Log("t");
            }
            finally
            {
                Log("f");
            }

            Log("e");
        }

        public static int Return(int x)
        {
            try
            {
                if (x == 1)
                {
                    return 1;
                }

                Log("t");
            }
            finally
            {
                Log("f");
            }

            Log("e");
            return 2;
        }

        public static void ReturnVoid(int x)
        {
            try
            {
                if (x == 1)
                {
                    return;
                }

                Log("t");
            }
            finally
            {
                Log("f");
            }

            Log("e");
        }

        public static int ReturnValueIsKept(int x)
        {
            try
            {
                return x;
            }
            finally
            {
                x = 100;
                Log("f");
            }
        }

        public static void Loop(int x)
        {
            for (int i = 0; i < 4; i++)
            {
                try
                {
                    if (i == x)
                    {
                        continue;
                    }

                    if (i == x + 1)
                    {
                        break;
                    }

                    Log("t");
                }
                finally
                {
                    Log("f");
                }

                Log("l");
            }

            Log("e");
        }

        public static void Nested(int x)
        {
            try
            {
                Log("a");
                try
                {
                    if (x == 1)
                    {
                        return;
                    }

                    Log("b");
                }
                finally
                {
                    Log("i");
                }

                Log("c");
            }
            finally
            {
                Log("o");
            }

            Log("e");
        }

        public static void Condition(int x)
        {
            try
            {
                Log("t");
            }
            finally
            {
                if (x > 3)
                {
                    Log("g");
                }
                else
                {
                    Log("l");
                }
            }

            Log("e");
        }

        public static void Catch(int x)
        {
            try
            {
                Log("t");
            }
            catch (System.InvalidOperationException)
            {
                Log("c");
            }
            finally
            {
                Log("f");
            }

            Log("e");
        }

        public static void InFinally(int x)
        {
            try
            {
                Log("t");
            }
            finally
            {
                try
                {
                    Log("a");
                }
                finally
                {
                    Log("b");
                }
            }

            Log("e");
        }

        public static void Switch(int x)
        {
            try
            {
                switch (x)
                {
                    case 1:
                        Log("1");
                        break;
                    case 2:
                        Log("2");
                        break;
                    case 3:
                        return;
                    case 4:
                        Log("4");
                        break;
                }
            }
            finally
            {
                Log("f");
            }

            Log("e");
        }

        public static void Using(int x)
        {
            using (new System.IO.StringReader("s"))
            {
                Log("t");
            }

            Log("e");
        }

        public static string TypeOf(int x)
        {
            try
            {
                return typeof(FinallyBlocks).Name;
            }
            finally
            {
                Log("f");
            }
        }
    }
}
