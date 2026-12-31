Imports System.Collections.Generic
Imports System.Threading.Tasks

''' <summary>
''' Constructs for which the Visual Basic compiler generates classes with a dollar sign in their name.
''' </summary>
Public Class GeneratedNames

    Public Shared Sub Touch(value As Integer)
    End Sub

    Public Function Closure(offset As Integer) As System.Func(Of Integer, Integer)
        Return Function(x) x + offset
    End Function

    Public Iterator Function Numbers() As IEnumerable(Of Integer)
        Touch(1)
        Yield 1
    End Function

    Public Async Function Wait(task As Task) As Task
        Await task
        Touch(2)
    End Function

End Class
