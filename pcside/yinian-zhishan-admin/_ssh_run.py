import os, sys, paramiko

host = os.environ.get("SSH_HOST", "60.205.145.146")
user = os.environ.get("SSH_USER", "root")
pwd = os.environ.get("SSH_PWD", "")
if not pwd:
    pf = os.path.join(os.path.dirname(os.path.abspath(__file__)), "_pwd.txt")
    if os.path.exists(pf):
        pwd = open(pf, encoding="utf-8").read().strip()
cmd = sys.argv[1] if len(sys.argv) > 1 else "echo hello"

c = paramiko.SSHClient()
c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
c.connect(host, port=22, username=user, password=pwd, timeout=25, allow_agent=False, look_for_keys=False)
stdin, stdout, stderr = c.exec_command(cmd, timeout=120)
out = stdout.read().decode("utf-8", "replace")
err = stderr.read().decode("utf-8", "replace")
code = stdout.channel.recv_exit_status()
c.close()
if out:
    sys.stdout.write(out)
if err:
    sys.stdout.write("[STDERR]\n" + err)
sys.stdout.write("[EXIT=%d]\n" % code)
