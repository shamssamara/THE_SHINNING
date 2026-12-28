"""THE SHINNING full-stack demo API.
Every write checks the JWT user + role + row ownership on the server.
No real card payments are processed. PostgreSQL owns the authoritative state.
"""
import io
import os
import re
import time
from collections import defaultdict
from contextlib import asynccontextmanager
from decimal import Decimal
from pathlib import Path
from uuid import uuid4

from fastapi import Depends, FastAPI, File, HTTPException, UploadFile
from fastapi.staticfiles import StaticFiles
from PIL import Image, UnidentifiedImageError
from pydantic import BaseModel, Field
from sqlalchemy import select, delete
from sqlalchemy.orm import Session, selectinload

from .db import Base, engine, get_db, SessionLocal
from .models import Address, CartItem, Order, OrderLine, Product, Review, User
from .security import current_user, only, password_hash, password_ok, token_for

MEDIA = Path(os.getenv('MEDIA_DIR', './media'))
MEDIA.mkdir(parents=True, exist_ok=True)
def uid(): return str(uuid4())
def fail(status: int, message: str): raise HTTPException(status, message)
def money(v): return round(float(v), 2)
def now_ms(): return int(time.time() * 1000)

class LoginRequest(BaseModel):
    role: str
    email: str
    password: str

class Registration(BaseModel):
    role: str
    name: str = Field(min_length=3, max_length=120)
    email: str
    password: str = Field(min_length=8, max_length=128)

class ProductPayload(BaseModel):
    title: str = Field(min_length=3, max_length=180)
    description: str = Field(min_length=10, max_length=5000)
    category: str = Field(min_length=2, max_length=60)
    price: Decimal = Field(gt=0, max_digits=12, decimal_places=2)
    oldPrice: Decimal = Field(ge=0, max_digits=12, decimal_places=2)
    stock: int = Field(ge=0, le=1_000_000)
    emoji: str = Field(default='🎁', max_length=16)
    imagePath: str = Field(default='', max_length=255)
    payments: list[str] = Field(min_length=1)

class Moderation(BaseModel):
    status: str
    reason: str = ''

class Delta(BaseModel):
    delta: int = Field(ge=-100, le=100)

class Checkout(BaseModel):
    address: str = Field(min_length=10, max_length=600)
    payment: str

class ReviewPayload(BaseModel):
    stars: int = Field(ge=1, le=5)
    comment: str = Field(min_length=3, max_length=1200)

class AddressPayload(BaseModel):
    label: str = Field(min_length=2, max_length=80)
    value: str = Field(min_length=10, max_length=600)
    makeDefault: bool = True

class StatusPayload(BaseModel):
    status: str

class ActivePayload(BaseModel):
    active: bool

PAY_METHODS = {'COD', 'BANK', 'CARD_DEMO'}
ORDER_EDGES = {
    'NEW': {'PROCESSING', 'CANCELLED'},
    'PROCESSING': {'SHIPPED', 'CANCELLED'},
    'SHIPPED': {'DELIVERED'},
    'DELIVERED': set(), 'CANCELLED': set()
}


def seed_demo(db: Session):
    if db.scalar(select(User.id).limit(1)):
        return
    names = [
        ('THE SHINNING Admin','admin@shinning.demo','ADMIN','Admin@123'),
        ('Tech Galaxy','seller@shinning.demo','SELLER','Seller@123'),
        ('Shine Fashion','fashion@shinning.demo','SELLER','Seller@123'),
        ('Demo Customer','customer@shinning.demo','CUSTOMER','Customer@123')]
    accounts = []
    for name,email,role,pw in names:
        user=User(id=uid(),name=name,email=email,role=role,passhash=password_hash(pw),active=True)
        db.add(user); accounts.append(user)
    # Persist demo users to the database BEFORE inserting dependent products.
    # The Product model refers to User via seller_id but has no ORM relationship;
    # without this explicit flush, SQLAlchemy may INSERT products first.
    # flush() remains in the same transaction, so failures still roll back.
    db.flush()
    goods = [
        ('سماعات لاسلكية برو','🎧','إلكترونيات',24.99),('ساعة ذكية ألترا','⌚','إلكترونيات',49.95),
        ('حقيبة يومية راقية','👜','أزياء',33.50),('حذاء رياضي عصري','👟','أزياء',29.00),
        ('كاميرا تصوير احترافية','📸','إلكترونيات',149.99),('عناية بالبشرة','🧴','جمال',18.75),
        ('مصباح مكتب LED','💡','منزل',14.99),('كرسي مكتب أنيق','🪑','منزل',89.00),
        ('لوحة مفاتيح ميكانيكية','⌨️','إلكترونيات',39.90),('حقيبة سفر خفيفة','🧳','أزياء',55),
        ('زجاجة حرارية','🥤','رياضة',12.5),('سجادة يوغا','🧘','رياضة',19.99)]
    for index,(title,emoji,cat,price) in enumerate(goods):
        seller=accounts[2] if cat in ('أزياء','جمال') else accounts[1]
        product=Product(id=uid(),seller_id=seller.id,title=title, description=f'{title} بجودة عالية وتصميم أنيق. منتج تجريبي قابل للطلب.', category=cat,
                 price=Decimal(str(price)),old_price=Decimal(str(round(price*1.35,2))),stock=12+3*index,
                 emoji=emoji,image_path='',payments='COD,BANK,CARD_DEMO',state='APPROVED',rejection_reason='')
        db.add(product)
    db.commit()

@asynccontextmanager
async def lifespan(_: FastAPI):
    Base.metadata.create_all(bind=engine)
    if os.getenv('SEED_DEMO','false').lower()=='true':
        with SessionLocal() as db: seed_demo(db)
    yield

app=FastAPI(title='THE SHINNING API',version='2.0.0',lifespan=lifespan)
app.mount('/media',StaticFiles(directory=str(MEDIA)),name='media')

@app.get('/health')
def health(): return {'status':'ok','app':'THE SHINNING','payments':'DEMO ONLY'}

def valid_email(value: str) -> str:
    email=value.strip().lower()
    if not re.fullmatch(r'[^\s@]{1,100}@[^\s@]{1,100}\.[^\s@]{2,50}',email): fail(422,'Invalid email')
    return email

@app.post('/api/v1/auth/register',status_code=201)
def register(data: Registration, db: Session=Depends(get_db)):
    only_roles=('SELLER','CUSTOMER')
    if data.role not in only_roles: fail(403,'Admin registrations are disabled')
    email=valid_email(data.email)
    if db.scalar(select(User.id).where(User.email==email)): fail(409,'Email already registered')
    user=User(id=uid(),name=data.name.strip(),email=email,role=data.role,passhash=password_hash(data.password),active=True)
    db.add(user);db.commit()
    return {'access_token':token_for(user),'user':user_public(user,True),'message':'Account created'}

@app.post('/api/v1/auth/login')
def login(data: LoginRequest, db: Session=Depends(get_db)):
    user=db.scalar(select(User).where(User.email==valid_email(data.email),User.role==data.role))
    if user is None or not user.active or not password_ok(data.password,user.passhash): fail(401,'Incorrect credentials or inactive account')
    return {'access_token':token_for(user),'user':user_public(user,True),'message':'Welcome'}

@app.get('/api/v1/auth/me')
def me(user: User=Depends(current_user)):
    return user_public(user,True)

def user_public(u:User, show_email:bool=False):
    return {'id':u.id,'name':u.name,'email':u.email if show_email else '', 'role':u.role,'salt':'','hash':'','active':u.active}

def product_public(p:Product):
    return {'id':p.id,'seller':p.seller_id,'title':p.title,'desc':p.description,'cat':p.category,
            'price':money(p.price),'old':money(p.old_price),'stock':p.stock,'emoji':p.emoji,'image':p.image_path,
            'payments':p.payments.split(','),'state':p.state,'reason':p.rejection_reason}

def review_public(r:Review):
    return {'id':r.id,'product':r.product_id,'user':r.user_id,'stars':r.stars,'comment':r.comment}

def order_public(o:Order):
    return {'id':o.id,'user':o.user_id,'seller':o.seller_id,'total':money(o.total),'payment':o.payment,
            'address':o.address,'state':o.status,'time':o.timestamp,
            'items':[{'product':l.product_id,'name':l.name,'price':money(l.price),'qty':l.qty} for l in o.lines]}

@app.get('/api/v1/sync')
def sync(user:User=Depends(current_user), db:Session=Depends(get_db)):
    if user.role=='ADMIN':
        products=db.scalars(select(Product)).all()
        users=db.scalars(select(User)).all()
        orders=db.scalars(select(Order).options(selectinload(Order.lines))).all()
        reviews=db.scalars(select(Review)).all()
    else:
        # Seller sees own listings (including PENDING/REJECTED), customer only publicly approved items.
        if user.role=='SELLER':
            products=db.scalars(select(Product).where(Product.seller_id==user.id)).all()
            orders=db.scalars(select(Order).where(Order.seller_id==user.id).options(selectinload(Order.lines))).all()
        else:
            products=db.scalars(select(Product).join(User,User.id==Product.seller_id).where(Product.state=='APPROVED',Product.stock>0,User.active==True)).all()
            orders=db.scalars(select(Order).where(Order.user_id==user.id).options(selectinload(Order.lines))).all()
        reviews=db.scalars(select(Review).where(Review.product_id.in_([p.id for p in products]))).all() if products else []
        # Seller public profile and own identity only: do not leak customer emails / admin users.
        seller_ids=set(p.seller_id for p in products)
        users=db.scalars(select(User).where(User.id.in_(seller_ids|{user.id}))).all()
    cart=db.scalars(select(CartItem).where(CartItem.user_id==user.id)).all() if user.role=='CUSTOMER' else []
    addresses=db.scalars(select(Address).where(Address.user_id==user.id)).all() if user.role=='CUSTOMER' else []
    return {
        'users':[user_public(u, u.id==user.id or user.role=='ADMIN') for u in users],
        'products':[product_public(p) for p in products],
        'reviews':[review_public(r) for r in reviews],
        'cart':[{'user':i.user_id,'product':i.product_id,'qty':i.qty} for i in cart],
        'orders':[order_public(o) for o in orders],
        'addresses':[{'id':a.id,'user':a.user_id,'label':a.label,'value':a.value,'default':a.is_default} for a in addresses]
    }

def visible(p:Product,db:Session):
    seller=db.get(User,p.seller_id)
    return p.state=='APPROVED' and p.stock>0 and seller is not None and seller.active

def get_product(product_id:str,db:Session) -> Product:
    p=db.get(Product,product_id)
    if p is None: fail(404,'Product not found')
    return p

@app.post('/api/v1/products',status_code=201)
def create_product(data:ProductPayload,user:User=Depends(current_user),db:Session=Depends(get_db)):
    only(user,'SELLER','ADMIN')
    payload=validated_product(data)
    p=Product(id=uid(),seller_id=user.id,**payload,state='APPROVED' if user.role=='ADMIN' else 'PENDING',rejection_reason='')
    db.add(p);db.commit()
    return {'message':'Listing submitted for review' if user.role=='SELLER' else 'Admin listing published','product':product_public(p)}

@app.put('/api/v1/products/{product_id}')
def update_product(product_id:str,data:ProductPayload,user:User=Depends(current_user),db:Session=Depends(get_db)):
    only(user,'SELLER','ADMIN')
    p=get_product(product_id,db)
    if user.role!='ADMIN' and p.seller_id!=user.id: fail(403,'Not your listing')
    for key,value in validated_product(data).items(): setattr(p,key,value)
    p.state='APPROVED' if user.role=='ADMIN' else 'PENDING'
    p.rejection_reason=''
    db.commit()
    return {'message':'Listing updated and sent for review' if user.role=='SELLER' else 'Listing updated','product':product_public(p)}

def validated_product(data:ProductPayload):
    if any(x not in PAY_METHODS for x in data.payments) or len(set(data.payments))!=len(data.payments): fail(422,'Invalid payment methods')
    # Seller may use only images uploaded on this server; no external URL injection.
    if data.imagePath and not re.fullmatch(r'/media/[a-f0-9]{32}\.webp',data.imagePath): fail(422,'Invalid image path')
    return dict(title=data.title.strip(),description=data.description.strip(),category=data.category.strip(),price=data.price,
                old_price=data.oldPrice,stock=data.stock,emoji=data.emoji,image_path=data.imagePath,
                payments=','.join(data.payments))

@app.delete('/api/v1/products/{product_id}')
def remove_product(product_id:str,user:User=Depends(current_user),db:Session=Depends(get_db)):
    only(user,'SELLER','ADMIN')
    p=get_product(product_id,db)
    if user.role!='ADMIN' and p.seller_id!=user.id: fail(403,'Not your listing')
    db.execute(delete(Review).where(Review.product_id==p.id))
    db.execute(delete(CartItem).where(CartItem.product_id==p.id))
    db.delete(p);db.commit()
    return {'message':'Listing deleted'}

@app.post('/api/v1/products/{product_id}/moderate')
def moderate_product(product_id:str,data:Moderation,user:User=Depends(current_user),db:Session=Depends(get_db)):
    only(user,'ADMIN')
    p=get_product(product_id,db)
    if data.status not in ('APPROVED','REJECTED'): fail(422,'Invalid moderation status')
    if data.status=='REJECTED' and len(data.reason.strip())<5: fail(422,'Rejection reason must be at least 5 characters')
    p.state=data.status
    p.rejection_reason=data.reason.strip() if data.status=='REJECTED' else ''
    if data.status=='REJECTED': db.execute(delete(CartItem).where(CartItem.product_id==p.id))
    db.commit()
    return {'message':'Listing approved' if data.status=='APPROVED' else 'Listing rejected with reason'}

@app.patch('/api/v1/users/{user_id}/active')
def active_user(user_id:str,data:ActivePayload,user:User=Depends(current_user),db:Session=Depends(get_db)):
    only(user,'ADMIN')
    victim=db.get(User,user_id)
    if not victim or victim.role=='ADMIN': fail(403,'Cannot modify that user')
    victim.active=data.active;db.commit()
    return {'message':'Account updated'}

@app.post('/api/v1/cart/{product_id}/add')
def cart_add(product_id:str,user:User=Depends(current_user),db:Session=Depends(get_db)):
    only(user,'CUSTOMER')
    p=get_product(product_id,db)
    if not visible(p,db): fail(409,'Product unavailable')
    entry=db.scalar(select(CartItem).where(CartItem.user_id==user.id,CartItem.product_id==product_id))
    if entry:
        if entry.qty>=p.stock: fail(409,'Not enough stock')
        entry.qty+=1
    else:
        db.add(CartItem(id=uid(),user_id=user.id,product_id=product_id,qty=1))
    db.commit()
    return {'message':'Added to cart'}

@app.post('/api/v1/cart/{product_id}/delta')
def cart_delta(product_id:str,data:Delta,user:User=Depends(current_user),db:Session=Depends(get_db)):
    only(user,'CUSTOMER')
    if data.delta==0: fail(422,'Delta cannot be zero')
    entry=db.scalar(select(CartItem).where(CartItem.user_id==user.id,CartItem.product_id==product_id))
    if not entry: fail(404,'Not in cart')
    new_qty=entry.qty+data.delta
    if new_qty<=0: db.delete(entry)
    else:
        p=get_product(product_id,db)
        if not visible(p,db) or new_qty>p.stock: fail(409,'Product not available or insufficient stock')
        entry.qty=new_qty
    db.commit()
    return {'message':'Cart updated'}

@app.post('/api/v1/orders/checkout')
def checkout(data:Checkout,user:User=Depends(current_user),db:Session=Depends(get_db)):
    only(user,'CUSTOMER')
    if data.payment not in PAY_METHODS: fail(422,'Unsupported demo payment method')
    items=db.scalars(select(CartItem).where(CartItem.user_id==user.id)).all()
    if not items: fail(409,'Cart empty')
    # Lock products in stable ID order to serialize concurrent purchases on PostgreSQL.
    products=db.scalars(select(Product).where(Product.id.in_([c.product_id for c in items])).order_by(Product.id).with_for_update()).all()
    by_id={p.id:p for p in products}
    groups=defaultdict(list)
    for entry in items:
        p=by_id.get(entry.product_id)
        if not p or not visible(p,db) or p.stock < entry.qty: fail(409,'Product or quantity unavailable')
        if data.payment not in p.payments.split(','): fail(409,'Payment method not supported by all sellers')
        groups[p.seller_id].append((p,entry.qty))
    for seller_id,entries in groups.items():
        total=sum((p.price*qty for p,qty in entries),Decimal('0.00'))
        order=Order(id=uid(),user_id=user.id,seller_id=seller_id,total=total,payment=data.payment,
                    address=data.address.strip(),status='NEW',timestamp=now_ms())
        db.add(order)
        for p,qty in entries:
            p.stock-=qty
            db.add(OrderLine(id=uid(),order_id=order.id,product_id=p.id,name=p.title,price=p.price,qty=qty))
    for entry in items: db.delete(entry)
    db.commit()
    return {'message':'Demo order created; no real payment was processed','orders_created':len(groups)}

@app.patch('/api/v1/orders/{order_id}/status')
def update_order(order_id:str,data:StatusPayload,user:User=Depends(current_user),db:Session=Depends(get_db)):
    only(user,'ADMIN','SELLER')
    order=db.scalar(select(Order).where(Order.id==order_id).with_for_update().options(selectinload(Order.lines)))
    if not order: fail(404,'Order not found')
    if user.role=='SELLER' and order.seller_id!=user.id: fail(403,'Not your order')
    if data.status not in ORDER_EDGES.get(order.status,set()): fail(409,'Invalid order transition')
    if data.status=='CANCELLED':
        for line in order.lines:
            p=db.scalar(select(Product).where(Product.id==line.product_id).with_for_update())
            if p: p.stock+=line.qty
    order.status=data.status;db.commit()
    return {'message':'Order updated'}

@app.put('/api/v1/reviews/{product_id}')
def put_review(product_id:str,data:ReviewPayload,user:User=Depends(current_user),db:Session=Depends(get_db)):
    only(user,'CUSTOMER')
    p=get_product(product_id,db)
    seller=db.get(User,p.seller_id)
    if p.state!='APPROVED' or seller is None or not seller.active: fail(409,'Not a public listing')
    r=db.scalar(select(Review).where(Review.user_id==user.id,Review.product_id==product_id))
    if r: r.stars=data.stars; r.comment=data.comment.strip()
    else: db.add(Review(id=uid(),product_id=product_id,user_id=user.id,stars=data.stars,comment=data.comment.strip()))
    db.commit()
    return {'message':'Review saved'}

@app.delete('/api/v1/reviews/{review_id}')
def remove_review(review_id:str,user:User=Depends(current_user),db:Session=Depends(get_db)):
    only(user,'ADMIN','CUSTOMER')
    review=db.get(Review,review_id)
    if not review: fail(404,'Review not found')
    if user.role!='ADMIN' and review.user_id!=user.id: fail(403,'Not your review')
    db.delete(review);db.commit()
    return {'message':'Review deleted'}

@app.post('/api/v1/addresses')
def save_address(data:AddressPayload,user:User=Depends(current_user),db:Session=Depends(get_db)):
    only(user,'CUSTOMER')
    others=db.scalars(select(Address).where(Address.user_id==user.id)).all()
    existing=next((a for a in others if a.value.strip().lower()==data.value.strip().lower()),None)
    make_default=data.makeDefault or not others
    if make_default:
        for a in others: a.is_default=False
    if existing:
        existing.label=data.label.strip(); existing.value=data.value.strip()
        if make_default: existing.is_default=True
    else:
        db.add(Address(id=uid(),user_id=user.id,label=data.label.strip(),value=data.value.strip(),is_default=make_default))
    db.commit();return {'message':'Address saved'}

@app.patch('/api/v1/addresses/{address_id}/default')
def default_address(address_id:str,user:User=Depends(current_user),db:Session=Depends(get_db)):
    only(user,'CUSTOMER')
    addresses=db.scalars(select(Address).where(Address.user_id==user.id)).all()
    if not any(a.id==address_id for a in addresses): fail(404,'Address not found')
    for a in addresses: a.is_default=a.id==address_id
    db.commit();return {'message':'Default address updated'}

@app.delete('/api/v1/addresses/{address_id}')
def delete_address(address_id:str,user:User=Depends(current_user),db:Session=Depends(get_db)):
    only(user,'CUSTOMER')
    address=db.get(Address,address_id)
    if not address or address.user_id!=user.id: fail(404,'Address not found')
    was_default=address.is_default; db.delete(address);db.flush()
    if was_default:
        next_one=db.scalar(select(Address).where(Address.user_id==user.id).limit(1))
        if next_one: next_one.is_default=True
    db.commit();return {'message':'Address deleted'}

@app.post('/api/v1/media/upload')
async def upload_photo(file:UploadFile=File(...),user:User=Depends(current_user)):
    only(user,'SELLER','ADMIN')
    raw=await file.read(6_000_001)
    if len(raw)>6_000_000: fail(413,'Image exceeds 6 MB')
    try:
        with Image.open(io.BytesIO(raw)) as image:
            image.verify()
        with Image.open(io.BytesIO(raw)) as image:
            if image.width*image.height>20_000_000: fail(422,'Image dimensions too large')
            image.thumbnail((1600,1600))
            out=io.BytesIO();image.convert('RGB').save(out,'WEBP',quality=86)
    except (UnidentifiedImageError,OSError,ValueError):
        fail(422,'Not a valid image')
    name=f'{uuid4().hex}.webp'
    (MEDIA/name).write_bytes(out.getvalue())
    return {'imagePath':f'/media/{name}','message':'Image uploaded'}
