import javax.tools.*;import com.sun.source.tree.*;import com.sun.source.util.*;import java.nio.file.*;import java.util.*;import java.io.*;import java.util.stream.*;
final class Engine{
 record Unit(String name,String pkg,Path file,Set<String> imports,Set<String> tokens){}
 record Graph(SortedMap<String,Unit> units,SortedMap<String,Set<String>> edges,List<List<String>> cycles,int diagnostics){}
 static Graph scan(Path root)throws IOException{
  List<Path> files;try(var s=Files.walk(root)){files=s.filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)&&p.toString().endsWith(".java")).sorted().limit(1501).toList();}
  if(files.size()>1500)throw new IOException("Select a subtree containing at most 1500 Java files.");for(Path p:files)if(Files.size(p)>4_000_000)throw new IOException("Source file too large: "+p.getFileName());
  if(files.isEmpty())return new Graph(new TreeMap<>(),new TreeMap<>(),List.of(),0);
  JavaCompiler compiler=ToolProvider.getSystemJavaCompiler();if(compiler==null)throw new IOException("Run with a JDK, not a reduced Java runtime.");
  DiagnosticCollector<JavaFileObject> d=new DiagnosticCollector<>();SortedMap<String,Unit> units=new TreeMap<>();
  try(StandardJavaFileManager fm=compiler.getStandardFileManager(d,null,java.nio.charset.StandardCharsets.UTF_8)){
   JavacTask task=(JavacTask)compiler.getTask(null,fm,d,List.of("-proc:none"),null,fm.getJavaFileObjectsFromPaths(files));
   for(CompilationUnitTree cu:task.parse()){
    String pkg=cu.getPackageName()==null?"":cu.getPackageName().toString();Set<String> imports=new TreeSet<>();for(ImportTree i:cu.getImports())imports.add(i.getQualifiedIdentifier().toString());
    for(Tree type:cu.getTypeDecls())if(type instanceof ClassTree ct){String name=ct.getSimpleName().toString();if(name.isEmpty())continue;Set<String> ids=new TreeSet<>();new TreeScanner<Void,Void>(){public Void visitIdentifier(IdentifierTree n,Void v){ids.add(n.getName().toString());return super.visitIdentifier(n,v);}public Void visitMemberSelect(MemberSelectTree n,Void v){ids.add(n.toString());return super.visitMemberSelect(n,v);}}.scan(ct,null);String q=pkg.isEmpty()?name:pkg+"."+name;if(units.putIfAbsent(q,new Unit(q,pkg,Path.of(cu.getSourceFile().toUri()),Set.copyOf(imports),Set.copyOf(ids)))!=null)throw new IOException("Duplicate top-level type: "+q);}
   }
  }
  SortedMap<String,Set<String>> edges=new TreeMap<>();Map<String,List<String>> simple=new HashMap<>();for(String q:units.keySet())simple.computeIfAbsent(q.substring(q.lastIndexOf('.')+1),k->new ArrayList<>()).add(q);
  for(Unit u:units.values()){
   Set<String> links=new TreeSet<>();for(String i:u.imports()){String k=i;while(k.contains(".")){if(units.containsKey(k)){links.add(k);break;}k=k.substring(0,k.lastIndexOf('.'));}}
   for(String t:u.tokens()) {if(units.containsKey(t))links.add(t);String local=u.pkg().isEmpty()?t:u.pkg()+"."+t;if(units.containsKey(local))links.add(local);for(String q:simple.getOrDefault(t,List.of()))if(u.imports().contains(q.substring(0,Math.max(0,q.lastIndexOf('.')))+".*"))links.add(q);}
   links.remove(u.name());edges.put(u.name(),links);
  }
  return new Graph(units,edges,cycles(edges),d.getDiagnostics().size());
 }
 static List<List<String>> cycles(Map<String,Set<String>> edges){Map<String,Integer> idx=new HashMap<>(),low=new HashMap<>();Deque<String> stack=new ArrayDeque<>();Set<String> active=new HashSet<>();List<List<String>> result=new ArrayList<>();int[] next={0};for(String q:edges.keySet())if(!idx.containsKey(q))visit(q,edges,idx,low,stack,active,result,next);return result;}
 static void visit(String v,Map<String,Set<String>> e,Map<String,Integer> idx,Map<String,Integer> low,Deque<String> stack,Set<String> active,List<List<String>> out,int[] next){idx.put(v,next[0]);low.put(v,next[0]++);stack.push(v);active.add(v);for(String w:e.get(v)){if(!idx.containsKey(w)){visit(w,e,idx,low,stack,active,out,next);low.put(v,Math.min(low.get(v),low.get(w)));}else if(active.contains(w))low.put(v,Math.min(low.get(v),idx.get(w)));}if(low.get(v).equals(idx.get(v))){List<String> group=new ArrayList<>();String w;do{w=stack.pop();active.remove(w);group.add(w);}while(!w.equals(v));if(group.size()>1){Collections.sort(group);out.add(group);}}}
}
