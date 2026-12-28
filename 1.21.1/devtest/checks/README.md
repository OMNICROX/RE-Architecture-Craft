Checks over every shape's model that run without the game (seconds instead of minutes).

Build the classes once (`./gradlew :neoforge:compileJava`), then:

    R=neoforge/build; GSON=<gson-2.x.jar>
    javac -cp $R/classes/java/main -d /tmp/checks devtest/checks/*.java
    java -cp /tmp/checks:$R/classes/java/main:$R/resources/main:$GSON NormalCheck

- NormalCheck: corners on sloped and curved faces whose normal points away from the face (shading follows the normal),
  and creases where faces of one smooth surface meet with different normals. Must say FLAGGED 0.
- MeshCheck: long thin triangles on slopes and curves (informative; cylinder strips are fine).
