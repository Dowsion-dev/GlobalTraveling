from pathlib import Path
import struct,re
base=Path('src/smali_classes3/com/kankan/globaltraveling')
a=base/'MainActivity.smali'
s=a.read_text()
for field in ['currentLat','currentLng','currentName','tvStatus','webView']:
    s=s.replace('.field private '+field+':','.field '+field+':')
i=s.index('    return-void',s.index('.method private initApp()V'))
s=s[:i]+'''    invoke-static {p0}, Lcom/kankan/globaltraveling/Favorites;->attach(Lcom/kankan/globaltraveling/MainActivity;)V
'''+s[i:]
s+='''
.method chooseFavorite(DDLjava/lang/String;)V
    .locals 0
    invoke-direct/range {p0 .. p5}, Lcom/kankan/globaltraveling/MainActivity;->updateSelection(DDLjava/lang/String;)V
    return-void
.end method
'''
# JS marker does not use the label. Avoid inserting arbitrary names into JavaScript.
i=s.index('    invoke-virtual {v1, p5}',s.index('const-string v2, "jsSetStart("'))
s=s[:i]+'    const-string p5, ""\n'+s[i:]
i=s.index('    move-object/from16 v0, p1',s.index('.method private saveHistory'))
j=s.index('\n',i)
s=s[:j]+'''
    const-string v1, ","
    const-string v2, "，"
    invoke-virtual {v0, v1, v2}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;
    move-result-object v0
    const-string v1, "|"
    const-string v2, "｜"
    invoke-virtual {v0, v1, v2}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;
    move-result-object v0
    move-object/16 p1, v0
'''+s[j:]
a.write_text(s)
h=base/'HookMain.smali'
s=h.read_text()
i=s.index('.method private getDrift()D')
j=s.index('.end method',i)
s=s[:i]+'''.method private getDrift()D
    .locals 2
    const-wide/16 v0, 0
    return-wide v0
'''+s[j:]
i=s.index('    .line 800',s.index('.method private readFromTmp'))
s=s[:i]+'''    invoke-static {v4, v10, v11, v12, v13}, Lcom/kankan/globaltraveling/FixedPoint;->position([Ljava/lang/String;DD)[D
    move-result-object v9
    aget-wide v10, v9, v7
    aget-wide v12, v9, v8

'''+s[i:]
h.write_text(s)
m=Path('src/AndroidManifest.xml')
b=bytearray(m.read_bytes())
old='1.2'.encode('utf-16le')
assert b.count(old)==1
b=b.replace(old,'1.3'.encode('utf-16le'))
u=lambda i:struct.unpack_from('<I',b,i)[0]
off=8+u(12)
assert u(off)&65535==0x180
idx=b.index(struct.pack('<I',0x0101021b),off+8,off+u(off))
idx=(idx-off-8)//4
attr=struct.pack('<IIII',idx,0xffffffff,0x10000008,3)
assert b.count(attr)==1
b[b.index(attr)+12]=4
m.write_bytes(b)
