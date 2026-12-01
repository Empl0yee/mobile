"""Run: python backend/test_demo_network.py. Temporary DB, no personal data."""
import json, tempfile, threading, unittest
from datetime import datetime
from pathlib import Path
from urllib.request import urlopen, Request
from urllib.error import HTTPError
from http.server import ThreadingHTTPServer
import demo_network as demo

class ApiTest(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory()
        self.original_db,self.original_clock=demo.DB,demo.clock
        demo.DB=str(Path(self.tmp.name)/'test.sqlite3')
        demo.clock=lambda: datetime(2026,12,7,7,0)
        self.server=ThreadingHTTPServer(('127.0.0.1',0),demo.Handler)
        self.thread=threading.Thread(target=self.server.serve_forever,daemon=True); self.thread.start()
        self.base=f'http://127.0.0.1:{self.server.server_port}'
    def tearDown(self):
        self.server.shutdown();self.server.server_close();self.thread.join()
        demo.DB,demo.clock=self.original_db,self.original_clock
        self.tmp.cleanup()
    def request(self,path,payload=None):
        req=Request(self.base+path,data=None if payload is None else json.dumps(payload).encode(),headers={'Content-Type':'application/json'})
        try:
            with urlopen(req,timeout=3) as r:return r.status,json.load(r)
        except HTTPError as e:return e.code,json.load(e)
    def slot(self,hour=8,room='603',floor=1,day='2026-12-07',dorm='6'):
        return dict(dorm=dorm,room=room,floor=floor,date=day,hour=hour)
    def result(self,path,payload):return self.request(path,payload)[1][0]['result']
    def test_notices_success_empty_failure_invalid(self):
        self.assertEqual(len(self.request('/dorms/6/notices')[1]),3)
        self.assertEqual(self.request('/dorms/6/notices?mode=empty'),(200,[]))
        self.assertEqual(self.request('/dorms/6/notices?mode=error')[0],500)
        self.assertIsInstance(self.request('/dorms/6/notices?mode=invalid')[1],dict)
    def test_layout_and_isolation(self):
        for dorm,count in [('1',1),('6',7),('8',10)]: self.assertEqual(len(self.request(f'/dorms/{dorm}/slots/2026-12-08')[1]),count)
        self.assertEqual(self.request('/dorms/8/slots/2026-12-07'),(200,[]))
        self.assertEqual(self.request('/dorms/8/slots/2026-02-31')[0],400)
        self.assertEqual(self.request('/dorms/9/notices')[0],404)
    def test_registration(self):
        self.assertEqual(self.request('/registration/status',[{'room':'603'}])[1][0]['status'],'APPROVED')
        self.assertEqual(self.request('/registration/status',[{'room':'012'}])[1][0]['status'],'REJECTED')
    def test_booking_cancel_limit_and_idempotence(self):
        slots=[self.slot(8),self.slot(10),self.slot(12)]
        self.assertEqual(self.result('/bookings',slots),'OK')
        self.assertEqual(self.result('/bookings',slots),'OK')
        self.assertEqual(self.result('/bookings',[self.slot(14)]),'LIMIT')
        self.assertEqual(self.result('/bookings',[self.slot(8,room='604')]),'TAKEN')
        self.assertEqual(self.result('/bookings',[self.slot(8,floor=2)]),'OVERLAP')
        self.assertEqual(len(self.request('/dorms/6/slots/2026-12-07')[1]),3)
        self.assertEqual(self.result('/bookings/cancel',slots[:2]),'OK')
        self.assertEqual(self.result('/bookings/cancel',slots[:2]),'OK')
        self.assertEqual(self.result('/bookings',[self.slot(14),self.slot(16)]),'OK')
        self.assertEqual(self.result('/bookings',[self.slot(18,day='2026-12-14')]),'OK')
    def test_atomic_conflict_and_date_rules(self):
        self.assertEqual(self.result('/bookings',[self.slot(10,room='604')]),'OK')
        self.assertEqual(self.result('/bookings',[self.slot(8),self.slot(10)]),'TAKEN')
        self.assertEqual(self.request('/dorms/6/slots/2026-12-07')[1],[{'floor':1,'hour':10}])
        self.assertEqual(self.result('/bookings',[self.slot(12,day='2026-12-08')]),'TAKEN')
        self.assertEqual(self.result('/bookings',[self.slot(day='2026-12-06')]),'PAST')
        self.assertEqual(self.result('/bookings',[self.slot(day='2027-01-01')]),'OUTSIDE_MONTH')
        self.assertEqual(self.result('/bookings',[self.slot(floor=0)]),'INVALID')
    def test_failed_request_no_mutation(self):
        self.assertEqual(self.request('/bookings?mode=error',[self.slot()])[0],500)
        self.assertIsInstance(self.request('/bookings?mode=invalid',[self.slot()])[1],dict)
        self.assertEqual(self.request('/dorms/6/slots/2026-12-07'),(200,[]))
        self.assertEqual(self.result('/bookings',[self.slot()]),'OK')

if __name__=='__main__': unittest.main()
