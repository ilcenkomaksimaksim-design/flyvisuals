package flyvisuals;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;

/** Применяет ViewModel и Sword Lay к матрице отрисовки предмета в руке. */
public class ViewModelFx {
    // примерная точка, где находится рука на экране (камера-пространство)
    static final float PX = 0.56f, PY = -0.52f, PZ = -0.72f;

    public static void apply(AbstractClientPlayerEntity p, Hand hand, ItemStack item, MatrixStack m) {
        Module vm = Modules.VIEWMODEL, sl = Modules.SWORD_LAY;
        boolean vmOn = vm != null && vm.enabled;
        boolean slOn = sl != null && sl.enabled && item.isIn(ItemTags.SWORDS);
        if (!vmOn && !slOn) return;

        Arm arm = hand == Hand.MAIN_HAND ? p.getMainArm() : p.getMainArm().getOpposite();
        float side = arm == Arm.RIGHT ? 1f : -1f;

        if (vmOn) {
            m.translate(vm.get("Сдвиг X") * side, vm.get("Сдвиг Y"), vm.get("Сдвиг Z"));
            float s = vm.get("Размер");
            m.translate(PX * side, PY, PZ);
            m.scale(s, s, s);
            rotate(m, vm.get("Поворот X"), vm.get("Поворот Y") * side, vm.get("Поворот Z") * side);
            m.translate(-PX * side, -PY, -PZ);
        }
        if (slOn) {
            m.translate(sl.get("Сдвиг X") * side, sl.get("Сдвиг Y"), sl.get("Сдвиг Z"));
            m.translate(PX * side, PY, PZ);
            rotate(m, sl.get("Наклон X"), sl.get("Наклон Y") * side, sl.get("Наклон Z") * side);
            m.translate(-PX * side, -PY, -PZ);
        }
    }

    static void rotate(MatrixStack m, float rx, float ry, float rz) {
        if (rx != 0) m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rx));
        if (ry != 0) m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ry));
        if (rz != 0) m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rz));
    }
}
