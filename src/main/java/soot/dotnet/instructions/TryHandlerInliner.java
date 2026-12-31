package soot.dotnet.instructions;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import soot.Body;
import soot.Local;
import soot.Scene;
import soot.SootClass;
import soot.Trap;
import soot.Unit;
import soot.UnitBox;
import soot.UnitPatchingChain;
import soot.Value;
import soot.dotnet.members.method.DotnetBody;
import soot.dotnet.proto.ProtoIlInstructions.IlBlockContainerMsg;
import soot.dotnet.types.DotNetBasicTypes;
import soot.jimple.Jimple;
import soot.jimple.NopStmt;
import soot.jimple.ReturnStmt;
import soot.jimple.ReturnVoidStmt;

/**
 * Jimple only knows catch handlers. Thus, finally and fault blocks are copied: for the exceptional path into a handler that
 * throws the exception again, and in case of a finally block also to every path that leaves the try block normally. The
 * copies are placed behind the try block, so that they are not guarded by the handler themselves.
 *
 * <p>
 * Limitation: The runtime searches the handler, including the evaluation of exception filters, before it executes any
 * finally or fault block. Here, the blocks are executed while the exception propagates, i.e. before the filters of
 * enclosing try blocks are evaluated. A filter observes the side effects of the inner blocks, and may thus have another
 * result.
 */
class TryHandlerInliner {
  private final DotnetBody dotnetBody;
  private final Body jb;
  private final Body tryBody;
  private final Body handlerBody;

  TryHandlerInliner(DotnetBody dotnetBody, Body jb, IlBlockContainerMsg tryBlock, IlBlockContainerMsg handlerBlock,
      CilBlockContainer.BlockContainerKind handlerKind) {
    this.dotnetBody = dotnetBody;
    this.jb = jb;
    this.tryBody = new CilBlockContainer(tryBlock, dotnetBody, CilBlockContainer.BlockContainerKind.TRY).jimplify();
    this.handlerBody = new CilBlockContainer(handlerBlock, dotnetBody, handlerKind).jimplify();
    if (tryBody.getUnits().isEmpty()) {
      tryBody.getUnits().add(Jimple.v().newNopStmt());
    }
  }

  void inlineFinally() {
    Map<Unit, Unit> exits = redirectExits();
    Unit tryStart = addTryBody();
    NopStmt end = Jimple.v().newNopStmt();

    // end of the try block
    Unit tryEnd = addHandlerCopy();
    jb.getUnits().add(Jimple.v().newGotoStmt(end));

    // return statements and jumps to other blocks
    for (Map.Entry<Unit, Unit> exit : exits.entrySet()) {
      jb.getUnits().add(exit.getKey());
      addHandlerCopy();
      jb.getUnits().add(exit.getValue());
    }

    addExceptionHandler(tryStart, tryEnd);
    jb.getUnits().add(end);
  }

  void inlineFault() {
    Unit tryStart = addTryBody();
    NopStmt end = Jimple.v().newNopStmt();
    Unit tryEnd = Jimple.v().newGotoStmt(end);
    jb.getUnits().add(tryEnd);
    addExceptionHandler(tryStart, tryEnd);
    jb.getUnits().add(end);
  }

  /**
   * Replaces everything that leaves the try block, except for exceptions, with a jump to a new unit.
   *
   * @return the new units and the statement that has to be executed after the finally block
   */
  private Map<Unit, Unit> redirectExits() {
    Jimple j = Jimple.v();
    UnitPatchingChain units = tryBody.getUnits();
    Map<Unit, Unit> exits = new LinkedHashMap<>();
    Map<String, Unit> exitOfLabel = new LinkedHashMap<>();
    Unit returnExit = null;
    Local returnValue = null;

    for (Unit unit : new ArrayList<>(units)) {
      if (unit instanceof ReturnStmt || unit instanceof ReturnVoidStmt) {
        // all returns share a copy; the value is evaluated before the finally block
        if (returnExit == null) {
          returnExit = j.newNopStmt();
          if (unit instanceof ReturnStmt) {
            returnValue = dotnetBody.variableManager.localGenerator
                .generateLocal(dotnetBody.getDotnetMethodSig().getSootMethodSignature().getReturnType());
            addLocal(returnValue);
            exits.put(returnExit, j.newReturnStmt(returnValue));
          } else {
            exits.put(returnExit, j.newReturnVoidStmt());
          }
        }
        Unit first = j.newGotoStmt(returnExit);
        units.swapWith(unit, first);
        first.addAllTagsOf(unit);
        if (unit instanceof ReturnStmt) {
          Value value = ((ReturnStmt) unit).getOp();
          Unit assign = j.newAssignStmt(returnValue, value);
          assign.addAllTagsOf(unit);
          units.insertBefore(assign, first);
          first = assign;
        }
        dotnetBody.blockEntryPointsManager.replaceEntryPoint(first, unit);
        continue;
      }
      for (UnitBox box : unit.getUnitBoxes()) {
        // all jumps within the try block are already resolved
        String label = dotnetBody.blockEntryPointsManager.getPlaceholderLabel(box.getUnit());
        if (label != null) {
          Unit exit = exitOfLabel.get(label);
          if (exit == null) {
            exit = j.newNopStmt();
            exitOfLabel.put(label, exit);
            exits.put(exit, j.newGotoStmt(dotnetBody.blockEntryPointsManager.createPlaceholder(label)));
          }
          box.setUnit(exit);
        }
      }
    }
    return exits;
  }

  private Unit addTryBody() {
    Unit first = tryBody.getUnits().getFirst();
    add(tryBody);
    return first;
  }

  /**
   * Adds a copy of the finally or fault block.
   *
   * @return first unit of the copy
   */
  private Unit addHandlerCopy() {
    NopStmt first = Jimple.v().newNopStmt();
    jb.getUnits().add(first);
    // the locals are shared by all copies
    add((Body) handlerBody.clone(true));
    for (Local l : handlerBody.getLocals()) {
      addLocal(l);
    }
    return first;
  }

  private void addExceptionHandler(Unit tryStart, Unit tryEnd) {
    Jimple j = Jimple.v();
    SootClass exceptionClass = Scene.v().getSootClass(DotNetBasicTypes.SYSTEM_EXCEPTION);
    Local exception = dotnetBody.variableManager.localGenerator.generateLocal(exceptionClass.getType());
    addLocal(exception);
    Unit handlerStart = j.newIdentityStmt(exception, j.newCaughtExceptionRef());
    // The traps of the try block come first, i.e. inner handlers take precedence.
    Trap trap = j.newTrap(exceptionClass, tryStart, tryEnd, handlerStart);
    jb.getTraps().add(trap);
    jb.getUnits().add(handlerStart);
    addHandlerCopy();
    jb.getUnits().add(j.newThrowStmt(exception));
  }

  private void add(Body body) {
    List<Local> locals = new ArrayList<>(body.getLocals());
    for (Local l : locals) {
      addLocal(l);
    }
    jb.getUnits().addAll(body.getUnits());
    jb.getTraps().addAll(body.getTraps());
  }

  private void addLocal(Local l) {
    if (!jb.getLocals().contains(l)) {
      jb.getLocals().add(l);
    }
  }
}
