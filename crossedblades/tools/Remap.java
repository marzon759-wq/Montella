import java.io.*; import java.nio.file.*; import java.util.*; import java.util.zip.*;
import org.objectweb.asm.*; import org.objectweb.asm.commons.*;
/** names: SRG jar -> resmi adlı jar.  reobf: derlenmiş sınıflar -> SRG adlı sınıflar. */
public class Remap {
  static Map<String,String> srg=new HashMap<>();
  static Map<String,String[]> up=new HashMap<>();               // sınıf -> üst sınıf + arayüzler
  static Map<String,Map<String,String>> own=new HashMap<>();    // sınıf -> (ad+tanım -> SRG)
  public static void main(String[] a) throws Exception {
    for (String l: Files.readAllLines(Path.of(a[1]))) { String[] p=l.split("\t"); srg.put(p[0],p[1]); }
    if (a[0].equals("names")) for (int i=2;i<a.length;i+=2) names(a[i],a[i+1]);
    else { Path in=Path.of(a[2]), out=Path.of(a[3]); for (int i=4;i<a.length;i++) index(a[i]); reobf(in,out); }
  }
  static void names(String in,String out) throws Exception {
    Remapper r=new Remapper(){
      public String mapMethodName(String o,String n,String d){return srg.getOrDefault(n,n);}
      public String mapInvokeDynamicMethodName(String n,String d){return srg.getOrDefault(n,n);}
      public String mapFieldName(String o,String n,String d){return srg.getOrDefault(n,n);} };
    try (ZipFile z=new ZipFile(in); ZipOutputStream o=new ZipOutputStream(new FileOutputStream(out))) {
      for (var e: Collections.list(z.entries())) if (e.getName().endsWith(".class")) {
        ClassWriter w=new ClassWriter(0); new ClassReader(z.getInputStream(e).readAllBytes()).accept(new ClassRemapper(w,r),ClassReader.SKIP_CODE|0);
        o.putNextEntry(new ZipEntry(e.getName())); o.write(w.toByteArray()); } }
  }
  static void index(String jar) throws Exception {
    try (ZipFile z=new ZipFile(jar)) { for (var e: Collections.list(z.entries())) if (e.getName().endsWith(".class")) scan(z.getInputStream(e).readAllBytes(),false); }
  }
  static void scan(byte[] b,boolean force) {
    new ClassReader(b).accept(new ClassVisitor(Opcodes.ASM9){ String c; Map<String,String> m=new HashMap<>();
      public void visit(int v,int ac,String n,String s,String su,String[] itf){ c=n; if(!force&&up.containsKey(n)){c=null;return;}
        List<String> l=new ArrayList<>(); if(su!=null)l.add(su); l.addAll(List.of(itf)); up.put(n,l.toArray(new String[0])); own.put(n,m); }
      public MethodVisitor visitMethod(int ac,String n,String d,String s,String[] x){ if(srg.containsKey(n)) m.put(srg.get(n)+d,n); return null; }
      public FieldVisitor visitField(int ac,String n,String d,String s,Object v){ if(srg.containsKey(n)) m.put(srg.get(n)+" "+d,n); return null; }
    },ClassReader.SKIP_CODE|ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
  }
  static String find(String o,String k){ Map<String,String> m=own.get(o); if(m==null) return null; String r=m.get(k); if(r!=null) return r;
    for(String u:up.get(o)){ r=find(u,k); if(r!=null) return r; } return null; }
  static String sam(String o,String n){ Map<String,String> m=own.get(o); if(m==null) return null;
    for(var e:m.entrySet()) if(e.getKey().startsWith(n+"(")) return e.getValue(); for(String u:up.get(o)){String r=sam(u,n); if(r!=null)return r;} return null; }
  static void reobf(Path in,Path out) throws Exception {
    List<Path> l; try(var s=Files.walk(in)){ l=s.filter(p->p.toString().endsWith(".class")).toList(); }
    for(Path p:l) scan(Files.readAllBytes(p),true);
    Remapper r=new Remapper(){
      public String mapMethodName(String o,String n,String d){ if(o.startsWith("["))return n; String s=find(o,n+d); return s==null?n:s; }
      public String mapInvokeDynamicMethodName(String n,String d){ String s=sam(Type.getReturnType(d).getInternalName(),n); return s==null?n:s; }
      public String mapFieldName(String o,String n,String d){ String s=find(o,n+" "+d); return s==null?n:s; } };
    for(Path p:l){ ClassWriter w=new ClassWriter(0); new ClassReader(Files.readAllBytes(p)).accept(new ClassRemapper(w,r),0);
      Path q=out.resolve(in.relativize(p)); Files.createDirectories(q.getParent()); Files.write(q,w.toByteArray()); }
    System.out.println(l.size()+" sınıf SRG adlarına çevrildi");
  }
}
