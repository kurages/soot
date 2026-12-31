package soot.dotnet.members.method;

import java.util.HashMap;
import java.util.Map;

import soot.Body;
import soot.Unit;
import soot.UnitBox;
import soot.jimple.Jimple;

/**
 * Part of DotnetBody. Manager for the jump targets of a method. The blocks and block containers of the ILSpy AST are
 * labeled with strings, which are unique within the method. Jumps are generated with a placeholder as target, which is
 * replaced with the first unit of the labeled block when that is known.
 */
public class BlockEntryPointsManager {

  /**
   * First units of the blocks and the end of the block containers
   */
  private final Map<String, Unit> entryPoints = new HashMap<>();

  /**
   * Labels of the placeholders
   */
  private final Map<Unit, String> placeholders = new HashMap<>();

  /**
   * Label of the end of a block container. Leaving the container continues there.
   *
   * @param entryBlockName
   *          name of the first block of the container
   * @return label
   */
  public static String getEndLabel(String entryBlockName) {
    return "END_" + entryBlockName;
  }

  public void putEntryPoint(String label, Unit entryUnit) {
    entryPoints.put(label, entryUnit);
  }

  /**
   * Creates a placeholder to be used as the target of a jump
   *
   * @param label
   *          label of the jump target
   * @return placeholder, which must not be added to a body
   */
  public Unit createPlaceholder(String label) {
    Unit placeholder = Jimple.v().newNopStmt();
    placeholders.put(placeholder, label);
    return placeholder;
  }

  /**
   * Label of a jump target that is not known yet
   *
   * @param target
   *          target of a jump
   * @return label, or null if the target is not a placeholder
   */
  public String getPlaceholderLabel(Unit target) {
    return placeholders.get(target);
  }

  /**
   * Replaces the placeholders whose label belongs to a unit of the given body. The other ones are left untouched, since
   * jumps may leave the block container the body has been created from.
   *
   * @param jb
   *          body with jumps
   */
  public void resolvePlaceholders(Body jb) {
    for (Unit unit : jb.getUnits()) {
      for (UnitBox box : unit.getUnitBoxes()) {
        String label = placeholders.get(box.getUnit());
        if (label != null) {
          Unit entryPoint = entryPoints.get(label);
          if (entryPoint != null && jb.getUnits().contains(entryPoint)) {
            box.setUnit(entryPoint);
          }
        }
      }
    }
  }

  /**
   * Checks that all jumps of the completed method have a target
   *
   * @param jb
   *          body of the whole method
   */
  public void checkAllResolved(Body jb) {
    for (Unit unit : jb.getUnits()) {
      for (UnitBox box : unit.getUnitBoxes()) {
        String label = placeholders.get(box.getUnit());
        if (label != null) {
          throw new RuntimeException("Unknown jump target " + label);
        }
      }
    }
  }

  /**
   * Updates the entry points after a unit has been replaced
   *
   * @param in
   *          new unit
   * @param out
   *          replaced unit
   */
  public void replaceEntryPoint(Unit in, Unit out) {
    entryPoints.replaceAll((label, unit) -> unit == out ? in : unit);
  }
}
