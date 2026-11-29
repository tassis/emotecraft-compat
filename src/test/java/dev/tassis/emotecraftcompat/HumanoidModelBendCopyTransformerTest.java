package dev.tassis.emotecraftcompat;

import dev.tassis.emotecraftcompat.mixin.OptionalCompatMixinPlugin;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class HumanoidModelBendCopyTransformerTest {
    @Test
    void injectsBendResetWithoutDependingOnTheObfuscatedMethodName() throws Exception {
        ClassNode target = new ClassNode();
        MethodNode copyMethod = new MethodNode(
                Opcodes.ACC_PUBLIC,
                "production_obfuscated_name",
                "(Lnet/minecraft/client/model/HumanoidModel;)V",
                null,
                null
        );
        copyMethod.instructions.add(new InsnNode(Opcodes.RETURN));
        target.methods.add(copyMethod);

        Method transformer = OptionalCompatMixinPlugin.class.getDeclaredMethod(
                "injectHumanoidModelBendCopyReset",
                ClassNode.class
        );
        transformer.setAccessible(true);
        assertEquals(1, transformer.invoke(null, target));

        MethodInsnNode callback = null;
        for (var instruction : copyMethod.instructions) {
            if (instruction instanceof MethodInsnNode methodInsn) {
                callback = methodInsn;
            }
        }
        assertNotNull(callback);
        assertEquals(
                "dev/tassis/emotecraftcompat/compat/PlayerAnimatorBendCompat",
                callback.owner
        );
        assertEquals("resetUncopiedBends", callback.name);
        assertEquals(
                "(Lnet/minecraft/client/model/HumanoidModel;Lnet/minecraft/client/model/HumanoidModel;)V",
                callback.desc
        );
    }
}
