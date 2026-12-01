"""Local-only fictional HTTP service; not a production or authenticated dormitory backend."""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse, parse_qs
from datetime import date, datetime, timedelta
from pathlib import Path
import json, re, sqlite3, os
try:
    from zoneinfo import ZoneInfo
    WARSAW = ZoneInfo('Europe/Warsaw')
except Exception:
    WARSAW = None  # On Windows without tzdata, use the PC's local clock (set it to Warsaw).

DB = os.getenv('DORM_DEMO_DB', str(Path(__file__).with_name('demo_network.sqlite3')))
FLOORS = {'1': 1, '6': 7, '8': 10}
HOURS = list(range(8,21,2))
def clock():
    return datetime.now(WARSAW).replace(tzinfo=None) if WARSAW else datetime.now()
def connect():
    con = sqlite3.connect(DB, timeout=10)
    con.execute('CREATE TABLE IF NOT EXISTS bookings (dorm TEXT, room TEXT, floor INTEGER, day TEXT, hour INTEGER, PRIMARY KEY(dorm,floor,day,hour), UNIQUE(dorm,room,day,hour))')
    return con

def fixture(dorm, day, floor, hour):
    return day.day % 2 == 0 and hour == 12 and 1 <= floor <= FLOORS[dorm]

def monday(d):
    return d - timedelta(days=d.weekday())

def validate(payload):
    if not isinstance(payload,list) or not 1 <= len(payload) <= 3: raise ValueError()
    result=[]
    for item in payload:
        d,r,f,h = item['dorm'],item['room'],item['floor'],item['hour']
        day=date.fromisoformat(item['date'])
        if d not in FLOORS or not isinstance(r,str) or not re.fullmatch(r'[0-9]{1,4}[A-Z]?',r) or type(f) is not int or type(h) is not int or not 1 <= f <= FLOORS[d] or h not in HOURS: raise ValueError()
        result.append((d,r,f,day.isoformat(),h))
    if len(set(result)) != len(result) or len({(b[0],b[1]) for b in result}) != 1: raise ValueError()
    return result

def change(payload,cancel=False):
    try: slots=validate(payload)
    except (ValueError,TypeError,KeyError): return 'INVALID'
    con=connect()
    try:
        con.execute('BEGIN IMMEDIATE')
        now=clock()
        for d,r,f,ds,h in slots:
            day=date.fromisoformat(ds); start=datetime.combine(day,datetime.min.time()).replace(hour=h)
            exact=con.execute('SELECT 1 FROM bookings WHERE dorm=? AND room=? AND floor=? AND day=? AND hour=?',(d,r,f,ds,h)).fetchone()
            if cancel:
                # Missing bookings are idempotent successes (legacy local bookings can be cancelled).
                if exact and start <= now: return 'PAST'
                con.execute('DELETE FROM bookings WHERE dorm=? AND room=? AND floor=? AND day=? AND hour=?',(d,r,f,ds,h))
                continue
            if exact: continue # Retry after lost response, including after the slot started.
            if start <= now: return 'PAST'
            if (day.year,day.month)!=(now.year,now.month): return 'OUTSIDE_MONTH'
            if fixture(d,day,f,h) or con.execute('SELECT 1 FROM bookings WHERE dorm=? AND floor=? AND day=? AND hour=?',(d,f,ds,h)).fetchone(): return 'TAKEN'
            if con.execute('SELECT 1 FROM bookings WHERE dorm=? AND room=? AND day=? AND hour=?',(d,r,ds,h)).fetchone(): return 'OVERLAP'
            week=monday(day)
            count=con.execute('SELECT COUNT(*) FROM bookings WHERE dorm=? AND room=? AND day BETWEEN ? AND ?',(d,r,week.isoformat(),(week+timedelta(days=6)).isoformat())).fetchone()[0]
            if count>=3: return 'LIMIT'
            con.execute('INSERT INTO bookings VALUES (?,?,?,?,?)',(d,r,f,ds,h))
        con.commit(); return 'OK'
    finally:
        if con.in_transaction: con.rollback()
        con.close()

class Handler(BaseHTTPRequestHandler):
    def mode(self):
        return parse_qs(urlparse(self.path).query).get('mode',['online'])[0]
    def failure(self):
        if self.mode()=='error': self.reply(500,{'error':'simulated failure'}); return True
        if self.mode()=='invalid': self.reply(200,{'unexpected':True}); return True
        return False
    def do_GET(self):
        if self.failure(): return
        u=urlparse(self.path)
        if u.path=='/health': return self.reply(200,[])
        m=re.fullmatch(r'/dorms/(1|6|8)/(notices|slots/(\d{4}-\d{2}-\d{2}))',u.path)
        if not m: return self.reply(404,{'error':'not found'})
        dorm,kind,day=m.groups()
        if kind=='notices':
            payload=[] if self.mode()=='empty' else [
                dict(id='water',title='Water supply interruption',titlePl='Przerwa w dostawie wody',body=f'Demo: water may be unavailable from 10:00 to 12:00 in DS {dorm}.',bodyPl=f'Przykład: brak wody od 10:00 do 12:00 w DS {dorm}.',important=True),
                dict(id='quiet',title='Quiet hours reminder',titlePl='Przypomnienie o ciszy nocnej',body='Demo reminder: respect quiet hours.',bodyPl='Przykład: przestrzegaj ciszy nocnej.',important=False),
                dict(id='welcome',title='Welcome to your dormitory',titlePl='Witaj w akademiku',body='Explore the resident guide.',bodyPl='Zapoznaj się z poradnikiem.',important=False)]
        else:
            try: d=date.fromisoformat(day)
            except ValueError: return self.reply(400,{'error':'invalid date'})
            occupied={(f,12) for f in range(1,FLOORS[dorm]+1)} if d.day%2==0 else set()
            con=connect()
            try: occupied.update(con.execute('SELECT floor,hour FROM bookings WHERE dorm=? AND day=?',(dorm,day)).fetchall())
            finally: con.close()
            payload=[{'floor':f,'hour':h} for f,h in sorted(occupied)]
        return self.reply(200,payload)
    def do_POST(self):
        if self.failure(): return
        try:
            n=int(self.headers.get('Content-Length','0'))
            if not 0<n<=10000: raise ValueError()
            payload=json.loads(self.rfile.read(n))
        except (ValueError,TypeError): return self.reply(400,{'error':'invalid request'})
        print(f'{self.command} {self.path} REQUEST: {json.dumps(payload,ensure_ascii=False)}',flush=True)
        path=urlparse(self.path).path
        if path=='/registration/status':
            try:
                room=payload[0]['room']
                if not isinstance(room,str) or not re.fullmatch(r'[0-9]{1,4}[A-Z]?',room): raise ValueError()
            except (TypeError,ValueError,KeyError,IndexError): return self.reply(400,{'error':'invalid fictional room'})
            return self.reply(200,[{'status':'REJECTED' if room.startswith('0') else 'APPROVED'}])
        if path in ('/bookings','/bookings/cancel'):
            try: return self.reply(200,[{'result':change(payload,path.endswith('/cancel'))}])
            except sqlite3.Error: return self.reply(500,{'error':'demo storage failure'})
        return self.reply(404,{'error':'not found'})
    def reply(self,status,payload):
        body=json.dumps(payload,ensure_ascii=False).encode('utf-8')
        print(f'{self.command} {self.path} -> {status}: {body.decode()}',flush=True)
        self.send_response(status);self.send_header('Content-Type','application/json; charset=utf-8');self.send_header('Content-Length',str(len(body)));self.end_headers();self.wfile.write(body)

if __name__=='__main__':
    print('Listening on http://127.0.0.1:8765; use fictional room codes.',flush=True)
    if WARSAW is None: print('Timezone database unavailable; using local PC clock. Set it to Europe/Warsaw.',flush=True)
    connect().close()
    ThreadingHTTPServer(('127.0.0.1',8765),Handler).serve_forever()
