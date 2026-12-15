"""로컬 조회 + 암호화된 로컬 삭제 이력. 운영 DB에 쓰거나 서버에 배포하지 않는다."""
from pathlib import Path
from urllib.parse import urlsplit
import os
import secrets
import shutil
import socket
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
STORE = Path.home() / 'Library/Application Support/law-admin-cafe24/preview-8099' if sys.platform == 'darwin' else Path.home() / '.local/share/law-admin-cafe24/preview-8099'


def main():
    os.umask(0o077)
    os.chdir(ROOT)
    with socket.socket() as probe:
        if probe.connect_ex(('127.0.0.1', 8099)) == 0:
            sys.exit('8099가 사용 중입니다. 실행 중인 서버는 변경하지 않았습니다.')
    STORE.mkdir(mode=0o700, parents=True, exist_ok=True)
    if STORE.is_symlink() or STORE.stat().st_uid != os.getuid() or STORE.stat().st_mode & 0o077:
        sys.exit('로컬 이력은 본인 전용 디렉터리에만 저장할 수 있습니다.')
    key = STORE / 'archive.key'
    if not key.exists():
        if (STORE / 'inquiries.mv.db').exists():
            sys.exit('기존 로컬 이력의 키가 없습니다. 새 키로 대체하지 않습니다.')
        with key.open('x') as f:
            f.write(secrets.token_hex(32) + '\n')
    if key.is_symlink() or key.stat().st_uid != os.getuid() or key.stat().st_mode & 0o077:
        sys.exit('로컬 이력 키의 소유자 또는 접근 권한을 확인하세요.')
    props = dict(line.split('=', 1) for line in (ROOT/'src/main/resources/db.properties').read_text().splitlines()
                 if '=' in line and not line.lstrip().startswith('#'))
    uri = urlsplit(props['db.url.local'].removeprefix('jdbc:'))
    if (uri.scheme, uri.hostname, uri.port, uri.path) != ('mariadb', 'shesy11.cafe24.com', 3306, '/shesy11') or uri.username or uri.password:
        sys.exit('기존 Cafe24 대상과 설정이 달라 실행하지 않습니다.')
    archive = STORE/'inquiries'
    env = dict(os.environ, LAW_PREVIEW_ARCHIVE_FILE=str(archive), LAW_PREVIEW_ARCHIVE_PASSWORD=key.read_text().strip(),
               LAW_PREVIEW_DB_URL='jdbc:mariadb://' + uri.netloc + uri.path + '?connectTimeout=8000&socketTimeout=30000&sessionVariables=tx_read_only=1',
               LAW_PREVIEW_DB_USER=props['db.username'], LAW_PREVIEW_DB_PASSWORD=props['db.password'])
    mvn = shutil.which('mvn')
    pom = (ROOT/'pom.xml').read_text()
    port = '<port>8080</port>'
    if not mvn or pom.count(port) != 1:
        sys.exit('Maven 또는 Jetty 포트 설정을 확인하세요.')
    # 프로젝트의 실시간 JSP와 target/classes를 사용한다. 임시 pom에는 비밀 값이 없다.
    with tempfile.NamedTemporaryFile(mode='w', prefix='.local-preview-', suffix='.xml', dir=ROOT) as local_pom:
        local_pom.write(pom.replace(port, '<host>127.0.0.1</host><port>8099</port>'))
        local_pom.flush()
        cmd = [mvn, '-q', '-f', local_pom.name, '-Plocal-preview']
        subprocess.run(cmd + ['compile'], check=True, env=env)
        deps = {n.findtext('{*}artifactId'): (n.findtext('{*}groupId'), n.findtext('{*}version'))
                for n in ET.fromstring(pom).findall('.//{*}dependency')}
        jars = []
        for artifact in ('h2', 'mariadb-java-client'):
            group, version = deps[artifact]
            jars.append(Path.home()/'.m2/repository'/group.replace('.', '/')/artifact/version/(artifact+'-'+version+'.jar'))
        cp = os.pathsep.join(map(str, [ROOT/'target/classes', *jars]))
        subprocess.run(['java', '--class-path', cp, str(ROOT/'tools/InitPreviewArchive.java'), str(archive)], check=True, env=env)
        print('http://127.0.0.1:8099/admin/login (Cafe24 조회 / 삭제 이력은 이 PC에만 저장)', flush=True)
        subprocess.run(cmd + ['jetty:run'], check=True, env=env)


if __name__ == '__main__':
    main()
