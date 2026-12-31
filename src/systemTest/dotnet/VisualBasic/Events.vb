Imports System.Collections.Generic

''' <summary>
''' Events, handlers and lambdas without captured variables.
''' </summary>
Public Class Events

    Public Event Named(value As Integer)

    Public WithEvents Source As Events

    Public Shared Sub Touch(value As Integer)
    End Sub

    Private Sub Source_Named(value As Integer) Handles Source.Named
        Touch(value)
    End Sub

    Public Sub AddLambdaHandler()
        AddHandler Source.Named, Sub(value) Touch(value)
    End Sub

    Public Sub AddAndRemoveHandler()
        AddHandler Source.Named, AddressOf Source_Named
        RemoveHandler Source.Named, AddressOf Source_Named
    End Sub

    Public Function Compare() As Integer
        Dim comparison As New System.Comparison(Of Integer)(Function(a, b) a - b)
        Return comparison(1, 2)
    End Function

    Public Sub ForEachItem(items As List(Of Integer))
        items.ForEach(Sub(item) Touch(item))
        items.Sort(Function(a, b) a - b)
    End Sub

    Public Sub Unused()
        Dim first As System.Action(Of Integer) = AddressOf Touch
        Dim second As System.Func(Of Integer, Integer) = Function(value) value + 1
        first(1)
    End Sub

    Public Sub RaiseNamed()
        RaiseEvent Named(3)
    End Sub

End Class
