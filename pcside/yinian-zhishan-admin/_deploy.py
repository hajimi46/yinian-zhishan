import os, sys, paramiko

HOST = "60.205.59.145"
USER = "root"
PWD = "LMQlmq824824"

def connect():
    c = paramiko.SSHClient()
    c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    c.connect(HOST, port=22, username=USER, password=PWD, timeout=25,
              allow_agent=False, look_for_keys=False)
    return c

mode = sys.argv[1] if len(sys.argv) > 1 else "exec"

if mode == "exec":
    cmd = sys.argv[2]
    c = connect()
    stdin, stdout, stderr = c.exec_command(cmd, timeout=300)
    out = stdout.read().decode("utf-8", "replace")
    err = stderr.read().decode("utf-8", "replace")
    code = stdout.channel.recv_exit_status()
    c.close()
    if out: sys.stdout.write(out)
    if err: sys.stdout.write("[STDERR]\n" + err)
    sys.stdout.write("[EXIT=%d]\n" % code)

elif mode == "put":
    local, remote = sys.argv[2], sys.argv[3]
    c = connect()
    sftp = c.open_sftp()
    sftp.put(local, remote)
    size = sftp.stat(remote).st_size
    sftp.close(); c.close()
    print("PUT OK %s -> %s (%d bytes)" % (local, remote, size))

elif mode == "get":
    remote, local = sys.argv[2], sys.argv[3]
    c = connect()
    sftp = c.open_sftp()
    sftp.get(remote, local)
    sftp.close(); c.close()
    print("GET OK %s -> %s (%d bytes)" % (remote, local, os.path.getsize(local)))
