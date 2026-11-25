# HDFS yardımcıları (source edilir). Hadoop klasörü kime aitse (hocanın kurulumunda "hadoop") HDFS o kullanıcıyla çalışır.
# Not: Ubuntu .bashrc etkileşimsiz kabukta erken çıktığı için PATH/JAVA_HOME burada açıkça verilir.
HADOOP_DIR=/usr/local/hadoop
HDFS_USER="$(stat -c %U "$HADOOP_DIR/logs" 2>/dev/null || stat -c %U "$HADOOP_DIR")"
HDFS_JAVA_HOME="${JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")}"
HDFS_ENV=(JAVA_HOME="$HDFS_JAVA_HOME" HADOOP_HOME="$HADOOP_DIR" PATH="$HADOOP_DIR/bin:$HADOOP_DIR/sbin:/usr/local/bin:/usr/bin:/bin")
as_hdfs() {  # komutu HDFS sahibinin kullanıcısıyla, Hadoop ortamıyla çalıştırır
  if [ "$HDFS_USER" = "$(id -un)" ]; then env "${HDFS_ENV[@]}" bash -c "$*"
  else sudo -u "$HDFS_USER" -H env "${HDFS_ENV[@]}" bash -c "$*"; fi
}
port_open() { timeout 1 bash -c "</dev/tcp/localhost/$1" 2>/dev/null; }
hdfs_up() { port_open 9000 && port_open 9866; }   # NameNode RPC + DataNode
