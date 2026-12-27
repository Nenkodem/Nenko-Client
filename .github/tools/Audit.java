import java.lang.classfile.*;
import java.lang.classfile.attribute.*;
import java.lang.classfile.constantpool.*;
import java.lang.constant.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;
import java.util.zip.*;

/** Usage: java Audit.java <classesDir> <mc.jar>...  Checks mod classes against Minecraft jars. */
public class Audit {
    static ZipFile zip;
    static Map<String, ClassModel> cache = new HashMap<>();
    static int errors, nClasses, nRefs, nMixins, nHandlers;

    static ClassModel load(String n) {
        if (cache.containsKey(n)) return cache.get(n);
        ClassModel cm = null;
        try {
            byte[] b = null;
            ZipEntry e = zip.getEntry(n + ".class");
            if (e != null) b = zip.getInputStream(e).readAllBytes();
            else if (n.startsWith("java/")) {
                try (var in = ClassLoader.getSystemResourceAsStream(n + ".class")) { if (in != null) b = in.readAllBytes(); }
            }
            if (b != null) cm = ClassFile.of().parse(b);
        } catch (Exception ex) { }
        cache.put(n, cm);
        return cm;
    }

    static boolean mc(String o) {
        return o.startsWith("net/minecraft/") || o.startsWith("com/mojang/blaze3d/") || o.startsWith("com/mojang/math/");
    }

    /** 1 found, 0 missing, -1 unknown (left the jar). */
    static int has(String owner, String name, String desc, boolean field, Set<String> seen) {
        if (!seen.add(owner)) return 0;
        ClassModel cm = load(owner);
        if (cm == null) return -1;
        if (field) {
            for (var f : cm.fields()) if (f.fieldName().stringValue().equals(name) && (desc == null || f.fieldType().stringValue().equals(desc))) return 1;
        } else {
            for (var m : cm.methods()) if (m.methodName().stringValue().equals(name) && (desc == null || m.methodType().stringValue().equals(desc))) return 1;
        }
        int res = 0;
        if (cm.superclass().isPresent()) { int r = has(cm.superclass().get().asInternalName(), name, desc, field, seen); if (r == 1) return 1; if (r == -1) res = -1; }
        for (var i : cm.interfaces()) { int r = has(i.asInternalName(), name, desc, field, seen); if (r == 1) return 1; if (r == -1) res = -1; }
        return res;
    }

    static List<Annotation> anns(Attribute<?> unused) { return List.of(); }

    static List<Annotation> ofClass(ClassModel c) {
        List<Annotation> r = new ArrayList<>();
        c.findAttribute(Attributes.runtimeInvisibleAnnotations()).ifPresent(a -> r.addAll(a.annotations()));
        c.findAttribute(Attributes.runtimeVisibleAnnotations()).ifPresent(a -> r.addAll(a.annotations()));
        return r;
    }
    static List<Annotation> ofMethod(MethodModel c) {
        List<Annotation> r = new ArrayList<>();
        c.findAttribute(Attributes.runtimeInvisibleAnnotations()).ifPresent(a -> r.addAll(a.annotations()));
        c.findAttribute(Attributes.runtimeVisibleAnnotations()).ifPresent(a -> r.addAll(a.annotations()));
        return r;
    }
    static List<Annotation> ofField(FieldModel c) {
        List<Annotation> r = new ArrayList<>();
        c.findAttribute(Attributes.runtimeInvisibleAnnotations()).ifPresent(a -> r.addAll(a.annotations()));
        c.findAttribute(Attributes.runtimeVisibleAnnotations()).ifPresent(a -> r.addAll(a.annotations()));
        return r;
    }

    static AnnotationValue el(Annotation a, String n) {
        for (var e : a.elements()) if (e.name().stringValue().equals(n)) return e.value();
        return null;
    }
    static List<String> strs(AnnotationValue v) {
        List<String> r = new ArrayList<>();
        if (v instanceof AnnotationValue.OfArray a) for (var x : a.values()) r.addAll(strs(x));
        else if (v instanceof AnnotationValue.OfString s) r.add(s.stringValue());
        return r;
    }
    static List<String> clss(AnnotationValue v) {
        List<String> r = new ArrayList<>();
        if (v instanceof AnnotationValue.OfArray a) for (var x : a.values()) r.addAll(clss(x));
        else if (v instanceof AnnotationValue.OfClass c) { String d = c.className().stringValue(); r.add(d.substring(1, d.length() - 1)); }
        return r;
    }
    static Annotation find(List<Annotation> l, String simple) {
        for (var a : l) if (a.className().stringValue().endsWith("/" + simple + ";")) return a;
        return null;
    }
    static void err(String s) { errors++; System.out.println("ERR  " + s); }

    static final Set<String> INJ = Set.of("Inject", "Redirect", "ModifyVariable", "ModifyConstant", "ModifyArg", "ModifyArgs", "WrapOperation", "WrapWithCondition", "ModifyExpressionValue", "ModifyReturnValue", "WrapMethod");

    // @Coerce Object: Mixin pozwala przyjac argument celu jako jego nadklase
    static boolean coercedMatch(MethodModel m, List<ClassDesc> handler, List<ClassDesc> target) {
        if (handler.size() != target.size()) return false;
        var pa = m.findAttribute(Attributes.runtimeInvisibleParameterAnnotations()).map(a -> a.parameterAnnotations()).orElse(List.of());
        for (int i = 0; i < handler.size(); i++) {
            if (handler.get(i).equals(target.get(i))) continue;
            boolean coerce = i < pa.size() && pa.get(i).stream().anyMatch(a -> a.className().stringValue().endsWith("/Coerce;"));
            if (!coerce || target.get(i).isPrimitive() || !handler.get(i).descriptorString().equals("Ljava/lang/Object;")) return false;
        }
        return true;
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args[0]);
        List<Path> files;
        try (var s = Files.walk(dir)) { files = s.filter(p -> p.toString().endsWith(".class")).sorted().collect(Collectors.toList()); }
        for (int ji = 1; ji < args.length; ji++) {
            zip = new ZipFile(args[ji]);
            cache.clear();
            errors = 0; nClasses = nRefs = nMixins = nHandlers = 0;
            System.out.println("===== " + args[ji]);
            Set<String> refErrs = new TreeSet<>();
            for (Path p : files) {
                ClassModel cm = ClassFile.of().parse(Files.readAllBytes(p));
                nClasses++;
                String me = cm.thisClass().asInternalName();
                // 1. binary references to Minecraft classes/members
                for (PoolEntry pe : cm.constantPool()) {
                    if (pe instanceof MemberRefEntry mr) {
                        String o = mr.owner().asInternalName();
                        if (o.startsWith("[") || !mc(o)) continue;
                        boolean field = pe instanceof FieldRefEntry; nRefs++;
                        int r = has(o, mr.name().stringValue(), mr.type().stringValue(), field, new HashSet<>());
                        if (r == 0 || (load(o) == null))
                            refErrs.add((load(o) == null ? "class missing " : (field ? "field missing " : "method missing ")) + o + "." + mr.name().stringValue() + mr.type().stringValue() + "   <- " + me.substring(me.lastIndexOf('/') + 1));
                    } else if (pe instanceof ClassEntry ce) {
                        String o = ce.asInternalName();
                        while (o.startsWith("[")) o = o.substring(1);
                        if (o.startsWith("L") && o.endsWith(";")) o = o.substring(1, o.length() - 1);
                        if (mc(o) && load(o) == null) refErrs.add("class missing " + o + "   <- " + me.substring(me.lastIndexOf('/') + 1));
                    }
                }
                // 2. mixins
                if (!me.contains("/mixin/")) continue;
                Annotation mx = find(ofClass(cm), "Mixin");
                if (mx == null) continue;
                List<String> targets = new ArrayList<>(clss(el(mx, "value")));
                for (String t : strs(el(mx, "targets"))) targets.add(t.replace('.', '/'));
                String tag = me.substring(me.lastIndexOf('/') + 1);
                List<ClassModel> tms = new ArrayList<>();
                for (String t : targets) {
                    ClassModel tm = load(t);
                    if (tm == null) System.out.println("WARN " + tag + ": target class missing " + t + " (mixin inactive)");
                    else tms.add(tm);
                }
                if (tms.isEmpty()) continue;
                nMixins++;
                for (var f : cm.fields()) {
                    Annotation sh = find(ofField(f), "Shadow");
                    if (sh == null) continue;
                    String n = f.fieldName().stringValue(), d = f.fieldType().stringValue();
                    boolean ok = false;
                    for (var tm : tms) if (has(tm.thisClass().asInternalName(), n, d, true, new HashSet<>()) != 0) ok = true;
                    if (!ok) err(tag + ": @Shadow field missing " + n + " " + d + " in " + targets);
                }
                for (var m : cm.methods()) {
                    List<Annotation> al = ofMethod(m);
                    String hn = m.methodName().stringValue();
                    String hd = m.methodType().stringValue();
                    if (find(al, "Shadow") != null) {
                        boolean ok = false;
                        for (var tm : tms) if (has(tm.thisClass().asInternalName(), hn, hd, false, new HashSet<>()) != 0) ok = true;
                        if (!ok) err(tag + ": @Shadow method missing " + hn + hd + " in " + targets);
                    }
                    Annotation acc = find(al, "Accessor"), inv = find(al, "Invoker");
                    if (acc != null || inv != null) {
                        Annotation a = acc != null ? acc : inv;
                        var v = el(a, "value");
                        String n = v instanceof AnnotationValue.OfString s ? s.stringValue() : null;
                        if (n == null) {
                            String x = hn;
                            for (String pre : acc != null ? new String[]{"get", "set", "is"} : new String[]{"invoke", "call"})
                                if (x.startsWith(pre) && x.length() > pre.length()) { x = x.substring(pre.length()); break; }
                            n = Character.toLowerCase(x.charAt(0)) + x.substring(1);
                        }
                        boolean ok = false;
                        for (var tm : tms) if (has(tm.thisClass().asInternalName(), n, null, acc != null, new HashSet<>()) != 0) ok = true;
                        if (!ok) err(tag + ": @" + (acc != null ? "Accessor field " : "Invoker method ") + n + " missing in " + targets);
                    }
                    for (var a : al) {
                        String an = a.className().stringValue();
                        an = an.substring(an.lastIndexOf('/') + 1, an.length() - 1);
                        if (!INJ.contains(an)) continue;
                        List<String> ms = strs(el(a, "method"));
                        var rq = el(a, "require");
                        String req = rq instanceof AnnotationValue.OfInt oi ? String.valueOf(oi.intValue()) : "def";
                        boolean headTail = an.equals("Inject");
                        if (headTail) {
                            var atv = el(a, "at");
                            List<Annotation> ats = new ArrayList<>();
                            if (atv instanceof AnnotationValue.OfArray arr) for (var x : arr.values()) if (x instanceof AnnotationValue.OfAnnotation oa) ats.add(oa.annotation());
                            if (ats.isEmpty()) headTail = false;
                            for (var at : ats) {
                                var vv = el(at, "value");
                                String s = vv instanceof AnnotationValue.OfString os ? os.stringValue() : "";
                                if (!(s.equals("HEAD") || s.equals("TAIL") || s.equals("RETURN"))) headTail = false;
                            }
                        }
                        for (String ms1 : ms) {
                            nHandlers++;
                            String name = ms1, desc = null;
                            int pi = ms1.indexOf('(');
                            if (pi >= 0) { name = ms1.substring(0, pi); desc = ms1.substring(pi); }
                            int sc = name.indexOf(';');
                            if (sc >= 0) name = name.substring(sc + 1);
                            boolean any = false, descOk = false;
                            List<String> cands = new ArrayList<>();
                            for (var tm : tms) {
                                for (var tmm : tm.methods()) {
                                    if (!tmm.methodName().stringValue().equals(name)) continue;
                                    String td = tmm.methodType().stringValue();
                                    if (desc != null && !td.startsWith(desc)) continue;
                                    any = true;
                                    cands.add(td);
                                    if (headTail) {
                                        var hp = new ArrayList<>(MethodTypeDesc.ofDescriptor(hd).parameterList());
                                        if (!hp.isEmpty()) hp.remove(hp.size() - 1);
                                        var tp = MethodTypeDesc.ofDescriptor(td).parameterList();
                                        // Mixin pozwala pominac wszystkie argumenty celu i przyjac samo CallbackInfo
                                        if (hp.isEmpty() || hp.equals(tp) || coercedMatch(m, hp, tp)) descOk = true;
                                    }
                                }
                            }
                            String where = tag + "." + hn + " @" + an + "(" + ms1 + ") require=" + req;
                            if (!any) {
                                if (!req.equals("0")) err(where + ": target method MISSING -> crash/failed at startup");
                                else System.out.println("WARN " + where + ": target method missing (inactive)");
                            } else if (headTail && !descOk) {
                                err(where + ": handler " + hd + " does not match target " + cands);
                            }
                        }
                    }
                }
            }
            for (String s : refErrs) { errors++; System.out.println("ERR  " + s); }
            System.out.println("----- " + args[ji] + ": " + errors + " problems (classes " + nClasses + ", refs " + nRefs + ", mixins " + nMixins + ", handlers " + nHandlers + ")");
        }
    }
}
