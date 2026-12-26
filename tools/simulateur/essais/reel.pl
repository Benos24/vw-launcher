undef $/; my $f=shift; open F,"<:raw",$f; my $t=<F>; close F;
my $n = $t =~ s/for \(ActivityManager\.RunningTaskInfo t : am\.getRunningTasks\(100\)\) \{.*?owners\.add\(n\.getPackageName\(\)\);\s*\}/for (String l : java.nio.file.Files.readAllLines(java.nio.file.Paths.get("\/data\/local\/tmp\/taches.txt"))) { String[] q = l.split(" "); ids.add(Integer.parseInt(q[0])); owners.add(q[1]); }/s;
die "reel: $n" if $n != 1; open F,">:raw",$f; print F $t; close F;
