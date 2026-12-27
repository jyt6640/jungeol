set -e
t=../toolchain
[ -f $t/json.jar ] || curl -fsSL https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar -o $t/json.jar
java -jar $t/ecj.jar -17 -proc:none -classpath $t/ort-linux.jar:$t/json.jar -d tests/classes src/app/jungeol/moment/{Encoder,Catalog}.java tests/Check.java
java -cp tests/classes:$t/ort-linux.jar:$t/json.jar app.jungeol.moment.Check > tests/actual.tsv
wc -l tests/actual.tsv
