.assembly extern System.Runtime
{
  .publickeytoken = (B0 3F 5F 7F 11 D5 0A 3A)
  .ver 8:0:0:0
}

.assembly Soot.SystemTest.Dotnet.IntermediateLanguage { }
.module Soot.SystemTest.Dotnet.IntermediateLanguage.dll

// The only type with this name.
.class public auto ansi beforefieldinit Soot.SystemTest.Dotnet.IntermediateLanguage.'Dollar$Name' extends [System.Runtime]System.Object
{
  .field private class [System.Runtime]System.EventHandler _changed

  .method public hidebysig specialname instance int32 get_Value() cil managed
  {
    ldc.i4 1111
    ret
  }

  .method public hidebysig specialname instance void add_Changed(class [System.Runtime]System.EventHandler 'value') cil managed
  {
    ldarg.0
    ldarg.1
    stfld class [System.Runtime]System.EventHandler Soot.SystemTest.Dotnet.IntermediateLanguage.'Dollar$Name'::_changed
    ret
  }

  .method public hidebysig specialname instance void remove_Changed(class [System.Runtime]System.EventHandler 'value') cil managed
  {
    ldarg.0
    ldnull
    stfld class [System.Runtime]System.EventHandler Soot.SystemTest.Dotnet.IntermediateLanguage.'Dollar$Name'::_changed
    ret
  }

  .property instance int32 Value()
  {
    .get instance int32 Soot.SystemTest.Dotnet.IntermediateLanguage.'Dollar$Name'::get_Value()
  }

  .event [System.Runtime]System.EventHandler Changed
  {
    .addon instance void Soot.SystemTest.Dotnet.IntermediateLanguage.'Dollar$Name'::add_Changed(class [System.Runtime]System.EventHandler)
    .removeon instance void Soot.SystemTest.Dotnet.IntermediateLanguage.'Dollar$Name'::remove_Changed(class [System.Runtime]System.EventHandler)
  }
}

// The nested type Outer+Inner and the type Outer$Inner are both named Outer$Inner in Soot.
.class public auto ansi beforefieldinit Soot.SystemTest.Dotnet.IntermediateLanguage.Outer extends [System.Runtime]System.Object
{
  .class nested public auto ansi beforefieldinit Inner extends [System.Runtime]System.Object
  {
    .field private class [System.Runtime]System.EventHandler _changed

    .method public hidebysig specialname instance int32 get_Value() cil managed
    {
      ldc.i4 2222
      ret
    }

    .method public hidebysig specialname instance void add_Changed(class [System.Runtime]System.EventHandler 'value') cil managed
    {
      ldarg.0
      ldarg.1
      stfld class [System.Runtime]System.EventHandler Soot.SystemTest.Dotnet.IntermediateLanguage.Outer/Inner::_changed
      ret
    }

    .method public hidebysig specialname instance void remove_Changed(class [System.Runtime]System.EventHandler 'value') cil managed
    {
      ldarg.0
      ldnull
      stfld class [System.Runtime]System.EventHandler Soot.SystemTest.Dotnet.IntermediateLanguage.Outer/Inner::_changed
      ret
    }

    .property instance int32 Value()
    {
      .get instance int32 Soot.SystemTest.Dotnet.IntermediateLanguage.Outer/Inner::get_Value()
    }

    .event [System.Runtime]System.EventHandler Changed
    {
      .addon instance void Soot.SystemTest.Dotnet.IntermediateLanguage.Outer/Inner::add_Changed(class [System.Runtime]System.EventHandler)
      .removeon instance void Soot.SystemTest.Dotnet.IntermediateLanguage.Outer/Inner::remove_Changed(class [System.Runtime]System.EventHandler)
    }
  }
}

.class public auto ansi beforefieldinit Soot.SystemTest.Dotnet.IntermediateLanguage.'Outer$Inner' extends [System.Runtime]System.Object
{
  .field private class [System.Runtime]System.EventHandler _changed

  .method public hidebysig specialname instance int32 get_Value() cil managed
  {
    ldc.i4 3333
    ret
  }

  .method public hidebysig specialname instance void add_Changed(class [System.Runtime]System.EventHandler 'value') cil managed
  {
    ldarg.0
    ldarg.1
    stfld class [System.Runtime]System.EventHandler Soot.SystemTest.Dotnet.IntermediateLanguage.'Outer$Inner'::_changed
    ret
  }

  .method public hidebysig specialname instance void remove_Changed(class [System.Runtime]System.EventHandler 'value') cil managed
  {
    ldarg.0
    ldnull
    stfld class [System.Runtime]System.EventHandler Soot.SystemTest.Dotnet.IntermediateLanguage.'Outer$Inner'::_changed
    ret
  }

  .property instance int32 Value()
  {
    .get instance int32 Soot.SystemTest.Dotnet.IntermediateLanguage.'Outer$Inner'::get_Value()
  }

  .event [System.Runtime]System.EventHandler Changed
  {
    .addon instance void Soot.SystemTest.Dotnet.IntermediateLanguage.'Outer$Inner'::add_Changed(class [System.Runtime]System.EventHandler)
    .removeon instance void Soot.SystemTest.Dotnet.IntermediateLanguage.'Outer$Inner'::remove_Changed(class [System.Runtime]System.EventHandler)
  }
}
