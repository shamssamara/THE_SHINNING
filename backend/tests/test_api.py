import os
import sys
import tempfile
from pathlib import Path

# SQLite-only tests, independent of running a PostgreSQL/Docker service.
TEST_DB = Path(tempfile.mkdtemp()) / 'test.db'
os.environ['DATABASE_URL'] = f'sqlite:///{TEST_DB}'
os.environ['JWT_SECRET'] = 'development_testing_secret_not_for_production_000000'
os.environ['SEED_DEMO'] = 'true'
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from fastapi.testclient import TestClient
from app.main import app


def auth(c, role, email, password):
    r=c.post('/api/v1/auth/login',json={'role':role,'email':email,'password':password})
    assert r.status_code==200, r.text
    return {'Authorization':'Bearer '+r.json()['access_token']}


def test_multidevice_approval_checkout_rbac_and_addresses():
    with TestClient(app) as c:
        seller=auth(c,'SELLER','seller@shinning.demo','Seller@123')
        admin=auth(c,'ADMIN','admin@shinning.demo','Admin@123')
        buyer=auth(c,'CUSTOMER','customer@shinning.demo','Customer@123')
        data={'title':'Excellent wireless mouse','description':'Wireless mouse for productivity and gaming.','category':'إلكترونيات',
              'price':10.5,'oldPrice':15,'stock':2,'emoji':'🖱️','imagePath':'','payments':['COD']}
        p=c.post('/api/v1/products',json=data,headers=seller)
        assert p.status_code==201,p.text
        pid=p.json()['product']['id']
        assert p.json()['product']['state']=='PENDING'
        assert pid not in [x['id'] for x in c.get('/api/v1/sync',headers=buyer).json()['products']]
        # A seller cannot publish its own product through a fake admin request.
        assert c.post(f'/api/v1/products/{pid}/moderate',json={'status':'APPROVED'},headers=seller).status_code==403
        rejected=c.post(f'/api/v1/products/{pid}/moderate',json={'status':'REJECTED','reason':'Missing photo'},headers=admin)
        assert rejected.status_code==200
        assert c.get('/api/v1/sync',headers=seller).json()['products'][-1]['reason']=='Missing photo'
        # Editing a rejected item resubmits it as pending.
        data['title']='Excellent wireless mouse v2'
        assert c.put(f'/api/v1/products/{pid}',json=data,headers=seller).json()['product']['state']=='PENDING'
        assert c.post(f'/api/v1/products/{pid}/moderate',json={'status':'APPROVED'},headers=admin).status_code==200
        assert pid in [x['id'] for x in c.get('/api/v1/sync',headers=buyer).json()['products']]
        assert c.post(f'/api/v1/cart/{pid}/add',headers=buyer).status_code==200
        assert c.post(f'/api/v1/cart/{pid}/add',headers=buyer).status_code==200
        assert c.post(f'/api/v1/cart/{pid}/add',headers=buyer).status_code==409
        addr=c.post('/api/v1/addresses',json={'label':'Home','value':'Amman Jordan test address 2026','makeDefault':True},headers=buyer)
        assert addr.status_code==200
        assert len(c.get('/api/v1/sync',headers=buyer).json()['addresses'])==1
        order=c.post('/api/v1/orders/checkout',json={'address':'Amman Jordan test address 2026','payment':'COD'},headers=buyer)
        assert order.status_code==200,order.text
        assert len(c.get('/api/v1/sync',headers=buyer).json()['cart'])==0
        seller_sync=c.get('/api/v1/sync',headers=seller).json()
        order_id=next(o['id'] for o in seller_sync['orders'] if any(i['product']==pid for i in o['items']))
        assert c.patch(f'/api/v1/orders/{order_id}/status',json={'status':'SHIPPED'},headers=seller).status_code==409
        assert c.patch(f'/api/v1/orders/{order_id}/status',json={'status':'PROCESSING'},headers=seller).status_code==200
        assert c.patch(f'/api/v1/orders/{order_id}/status',json={'status':'SHIPPED'},headers=seller).status_code==200
        assert c.put(f'/api/v1/reviews/{pid}',json={'stars':5,'comment':'Very good mouse'},headers=buyer).status_code==200  # may rate sold-out approved product
        # Another seller cannot edit the listing of a different seller.
        other=auth(c,'SELLER','fashion@shinning.demo','Seller@123')
        assert c.put(f'/api/v1/products/{pid}',json=data,headers=other).status_code==403
        # Admin can disable a seller; their products are no longer public.
        seller_id=seller_sync['users'][0]['id']
        # The own user may be first; use the product owner ID for certainty.
        seller_id=next(p['seller'] for p in seller_sync['products'] if p['id']==pid)
        assert c.patch(f'/api/v1/users/{seller_id}/active',json={'active':False},headers=admin).status_code==200
        assert pid not in [p['id'] for p in c.get('/api/v1/sync',headers=buyer).json()['products']]
        assert c.get('/api/v1/sync',headers=seller).status_code==401
