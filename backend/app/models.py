from sqlalchemy import Boolean, ForeignKey, Integer, Numeric, String, Text, UniqueConstraint, Index, BigInteger
from sqlalchemy.orm import Mapped, mapped_column, relationship
from .db import Base

class User(Base):
    __tablename__ = 'users'
    id: Mapped[str] = mapped_column(String(36), primary_key=True)
    name: Mapped[str] = mapped_column(String(120))
    email: Mapped[str] = mapped_column(String(255), unique=True, index=True)
    role: Mapped[str] = mapped_column(String(12), index=True)
    passhash: Mapped[str] = mapped_column(String(255))
    active: Mapped[bool] = mapped_column(Boolean, default=True)

class Product(Base):
    __tablename__ = 'products'
    id: Mapped[str] = mapped_column(String(36), primary_key=True)
    seller_id: Mapped[str] = mapped_column(ForeignKey('users.id'), index=True)
    title: Mapped[str] = mapped_column(String(180))
    description: Mapped[str] = mapped_column(Text)
    category: Mapped[str] = mapped_column(String(60))
    price: Mapped[float] = mapped_column(Numeric(12, 2))
    old_price: Mapped[float] = mapped_column(Numeric(12, 2), default=0)
    stock: Mapped[int] = mapped_column(Integer, default=0)
    emoji: Mapped[str] = mapped_column(String(16), default='🎁')
    image_path: Mapped[str] = mapped_column(String(255), default='')
    payments: Mapped[str] = mapped_column(String(255), default='COD')
    state: Mapped[str] = mapped_column(String(12), default='PENDING', index=True)
    rejection_reason: Mapped[str] = mapped_column(Text, default='')

class Review(Base):
    __tablename__ = 'reviews'
    __table_args__ = (UniqueConstraint('product_id', 'user_id'),)
    id: Mapped[str] = mapped_column(String(36), primary_key=True)
    product_id: Mapped[str] = mapped_column(ForeignKey('products.id'), index=True)
    user_id: Mapped[str] = mapped_column(ForeignKey('users.id'), index=True)
    stars: Mapped[int] = mapped_column(Integer)
    comment: Mapped[str] = mapped_column(Text)

class CartItem(Base):
    __tablename__ = 'cart_items'
    __table_args__ = (UniqueConstraint('user_id', 'product_id'),)
    id: Mapped[str] = mapped_column(String(36), primary_key=True)
    user_id: Mapped[str] = mapped_column(ForeignKey('users.id'), index=True)
    product_id: Mapped[str] = mapped_column(ForeignKey('products.id'))
    qty: Mapped[int] = mapped_column(Integer)

class Address(Base):
    __tablename__ = 'addresses'
    id: Mapped[str] = mapped_column(String(36), primary_key=True)
    user_id: Mapped[str] = mapped_column(ForeignKey('users.id'), index=True)
    label: Mapped[str] = mapped_column(String(80))
    value: Mapped[str] = mapped_column(String(600))
    is_default: Mapped[bool] = mapped_column(Boolean, default=False)

class Order(Base):
    __tablename__ = 'orders'
    id: Mapped[str] = mapped_column(String(36), primary_key=True)
    user_id: Mapped[str] = mapped_column(ForeignKey('users.id'), index=True)
    seller_id: Mapped[str] = mapped_column(ForeignKey('users.id'), index=True)
    total: Mapped[float] = mapped_column(Numeric(12, 2))
    payment: Mapped[str] = mapped_column(String(20))
    address: Mapped[str] = mapped_column(String(600))
    status: Mapped[str] = mapped_column(String(16), default='NEW')
    timestamp: Mapped[int] = mapped_column(BigInteger)
    lines: Mapped[list['OrderLine']] = relationship(back_populates='order', cascade='all,delete-orphan')

class OrderLine(Base):
    __tablename__ = 'order_lines'
    id: Mapped[str] = mapped_column(String(36), primary_key=True)
    order_id: Mapped[str] = mapped_column(ForeignKey('orders.id'), index=True)
    product_id: Mapped[str] = mapped_column(String(36))
    name: Mapped[str] = mapped_column(String(180))
    price: Mapped[float] = mapped_column(Numeric(12, 2))
    qty: Mapped[int] = mapped_column(Integer)
    order: Mapped[Order] = relationship(back_populates='lines')
