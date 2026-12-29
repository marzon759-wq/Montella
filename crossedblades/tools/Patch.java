import java.nio.file.*; import org.objectweb.asm.*;
/** adds a guarded early branch at the head of two methods; every other byte of those classes stays as in V33 */
public class Patch {
  static final String P="dev/rev/denji/";
  public static void main(String[] a) throws Exception {
    Path in=Path.of(a[0]), out=Path.of(a[1]); Files.createDirectories(out.resolve(P));
    int[] n={0};
    for (String c: new String[]{"Strike","Wang","Feats"}) {
      ClassReader r=new ClassReader(Files.readAllBytes(in.resolve(P+c+".class")));
      ClassWriter w=new ClassWriter(r,0);
      r.accept(new ClassVisitor(Opcodes.ASM9,w){
        public MethodVisitor visitMethod(int ac,String nm,String d,String s,String[] e){
          MethodVisitor v=super.visitMethod(ac,nm,d,s,e);
          boolean st=c.equals("Strike")&&nm.equals("at")&&d.equals("(L"+P+"Strike$S;Ljava/lang/String;I)V");
          boolean wl=c.equals("Wang")&&nm.equals("length")&&d.equals("(IL"+P+"Denji$Move;)I");
          boolean ff=c.equals("Feats")&&nm.equals("finish"); if(!st&&!wl&&!ff) return v; n[0]++;
          return new MethodVisitor(Opcodes.ASM9,v){
            public void visitCode(){ super.visitCode(); Label no=new Label();
              if(st){ visitLdcInsn("execution"); visitVarInsn(Opcodes.ALOAD,1); super.visitMethodInsn(182,"java/lang/String","equals","(Ljava/lang/Object;)Z",false); visitJumpInsn(153,no);
                visitVarInsn(Opcodes.ALOAD,0); visitFieldInsn(180,P+"Strike$S","f","I"); super.visitMethodInsn(184,P+"Kata","is","(I)Z",false); visitJumpInsn(153,no);
                visitVarInsn(Opcodes.ALOAD,0); visitVarInsn(Opcodes.ILOAD,2); super.visitMethodInsn(184,P+"KataFX","at","(L"+P+"Strike$S;I)V",false); visitInsn(177);
              } else if(ff){ visitVarInsn(Opcodes.ALOAD,0); visitFieldInsn(180,P+"Combat","form","I"); super.visitMethodInsn(184,P+"Kata","is","(I)Z",false); visitJumpInsn(153,no); visitInsn(177);
              } else { visitVarInsn(Opcodes.ALOAD,1); visitFieldInsn(178,P+"Denji$Move","EXECUTION","L"+P+"Denji$Move;"); visitJumpInsn(166,no);
                visitVarInsn(Opcodes.ILOAD,0); super.visitMethodInsn(184,P+"Kata","is","(I)Z",false); visitJumpInsn(153,no);
                visitVarInsn(Opcodes.ILOAD,0); super.visitMethodInsn(184,P+"Kata","length","(I)I",false); visitInsn(172); }
              visitLabel(no); visitFrame(Opcodes.F_NEW==0?0:Opcodes.F_SAME,0,null,0,null); }
            public void visitMaxs(int s,int l){ super.visitMaxs(Math.max(s,2),l); }
          };
        }},0);
      Files.write(out.resolve(P+c+".class"),w.toByteArray());
    }
    if(n[0]!=3) throw new Error("methods "+n[0]);
  }
}
