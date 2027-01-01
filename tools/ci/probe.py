import urllib.request,re,zipfile,io
G="https://dl.google.com/dl/android/maven2/"; C="https://repo1.maven.org/maven2/"
def get(u): return urllib.request.urlopen(u,timeout=60).read()
def vers(base,g,a):
    return re.findall(r"<version>(.*?)</version>",get(f"{base}{g.replace('.','/')}/{a}/maven-metadata.xml").decode())
for base,g,a in [(G,"com.android.tools.build","gradle"),(C,"org.jetbrains.kotlin","kotlin-gradle-plugin"),(G,"androidx.compose","compose-bom"),(G,"androidx.compose.material3","material3"),(G,"androidx.media3","media3-exoplayer"),(G,"androidx.navigation","navigation-compose"),(G,"androidx.activity","activity-compose"),(G,"androidx.lifecycle","lifecycle-viewmodel-compose"),(G,"androidx.core","core-ktx"),(G,"androidx.test.espresso","espresso-core"),(G,"androidx.test","runner"),(G,"androidx.test.ext","junit"),(G,"androidx.compose.ui","ui-test-junit4")]:
    v=vers(base,g,a); print(g,a,"| stable:",[x for x in v if not re.search("alpha|beta|rc|RC|Beta|dev",x)][-4:],"| latest:",v[-4:])
print(get("https://services.gradle.org/versions/current").decode()[:300])
