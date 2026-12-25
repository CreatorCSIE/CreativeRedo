import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

/**
 * ASM relocate（fat jar 制式，用户裁定 2026-12-25＝照搬 LegacyMCLocalization T1 方案，
 * 案卷㉝ qcl-android 教训）：org.objectweb.asm.* → com.creativeredo.agent.shaded.asm.*。
 * 动机：发布件不再要求外部 asm jar 同挂 classpath；且不走
 * appendToBootstrapClassLoaderSearch 老路——bootstrap append 劫持全 JVM 的
 * org.objectweb.asm.*，宿主自带第二份 ASM 时语义分家炸链（l10n 案卷㉝实证）。
 * 遮蔽改具名私有副本＝零全局劫持。asm-commons 仅 build-only，不入 jar。
 *
 * 用法：java AsmRelocate <classesDir> <asmJar>
 *  pass1: classesDir/com/creativeredo/agent/**.class 就地重映射（帧/签名/常量全腿，
 *         ASM 9.7 ClassRemapper 实证覆写 visitFrame→remapFrameTypes）。
 *  pass2: asmJar 内 org/objectweb/asm/**.class 重映射后落
 *         classesDir/com/creativeredo/agent/shaded/asm/**（module-info 跳过）。
 * ClassWriter(0) 直拷（增删零指令，帧原样重映射，无需重算）。
 */
public final class AsmRelocate {

    static final String PKG = "com/creativeredo/agent/";
    static final String FROM = "org/objectweb/asm/";
    static final String TO = PKG + "shaded/asm/";

    public static void main(String[] a) throws Exception {
        if (a.length != 2) throw new IllegalArgumentException("usage: AsmRelocate <classesDir> <asmJar>");
        final File dir = new File(a[0]);
        JarFile asmJar = new JarFile(a[1]);
        Remapper r = new Remapper() {
            public String map(String n) {
                return n.startsWith(FROM) ? TO + n.substring(FROM.length()) : n;
            }
        };
        List<File> ours = new ArrayList<File>();
        collect(new File(dir, PKG), ours);
        // idempotence guard: never re-remap previously shaded classes (rebuild without clean)
        List<File> fresh = new ArrayList<File>();
        for (File f : ours) {
            if (!f.getPath().replace('\\', '/').contains("/shaded/")) fresh.add(f);
        }
        ours = fresh;
        for (File f : ours) {
            byte[] in = read(new FileInputStream(f));
            byte[] out = remap(in, r);
            FileOutputStream fo = new FileOutputStream(f);
            fo.write(out);
            fo.close();
        }
        int n2 = 0;
        Enumeration<JarEntry> en = asmJar.entries();
        while (en.hasMoreElements()) {
            JarEntry e = en.nextElement();
            String nm = e.getName();
            if (!nm.endsWith(".class") || nm.equals("module-info.class")) continue;
            if (!nm.startsWith(FROM)) throw new IllegalStateException("unexpected asm entry: " + nm);
            byte[] out = remap(read(asmJar.getInputStream(e)), r);
            File dst = new File(new File(dir, TO), nm.substring(FROM.length()));
            dst.getParentFile().mkdirs();
            FileOutputStream fo = new FileOutputStream(dst);
            fo.write(out);
            fo.close();
            n2++;
        }
        asmJar.close();
        System.out.println("ASMRELOCATE-OK|ours=" + ours.size() + "|asm=" + n2);
    }

    static byte[] remap(byte[] in, Remapper r) {
        ClassReader cr = new ClassReader(in);
        ClassWriter cw = new ClassWriter(0);
        cr.accept(new ClassRemapper(cw, r), 0);
        return cw.toByteArray();
    }

    static void collect(File f, List<File> out) {
        if (!f.exists()) return;
        if (f.isDirectory()) {
            File[] cs = f.listFiles();
            for (int i = 0; i < cs.length; i++) collect(cs[i], out);
        } else if (f.getName().endsWith(".class")) {
            out.add(f);
        }
    }

    static byte[] read(InputStream in) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        in.close();
        return bo.toByteArray();
    }

    private AsmRelocate() {
    }
}
