import base64
import hashlib
import hmac
import os
import secrets
from datetime import datetime, timedelta, timezone
import jwt
from fastapi import Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy.orm import Session
from .db import get_db
from .models import User

SECRET = os.getenv('JWT_SECRET', 'ONLY_DEV_NOT_FOR_PUBLIC_USE__REPLACE_ME_NOW_12345')
ALGORITHM = 'HS256'
bearer = HTTPBearer(auto_error=False)

def password_hash(password: str) -> str:
    salt = secrets.token_bytes(16)
    digest = hashlib.pbkdf2_hmac('sha256', password.encode(), salt, 210_000)
    return 'pbkdf2_sha256$210000$'+base64.b64encode(salt).decode()+'$'+base64.b64encode(digest).decode()

def password_ok(password: str, encoded: str) -> bool:
    try:
        method, rounds, salt, expected = encoded.split('$', 3)
        if method != 'pbkdf2_sha256' or not 100_000 <= int(rounds) <= 1_000_000: return False
        actual = hashlib.pbkdf2_hmac('sha256', password.encode(), base64.b64decode(salt), int(rounds))
        return hmac.compare_digest(actual, base64.b64decode(expected))
    except (ValueError, TypeError):
        return False

def token_for(user: User) -> str:
    now = datetime.now(timezone.utc)
    return jwt.encode({'sub': user.id, 'role':user.role, 'iat':now, 'exp':now+timedelta(hours=12)}, SECRET, algorithm=ALGORITHM)

def current_user(creds: HTTPAuthorizationCredentials | None = Depends(bearer), db: Session = Depends(get_db)) -> User:
    if creds is None: raise HTTPException(401, 'Login required')
    try:
        payload = jwt.decode(creds.credentials, SECRET, algorithms=[ALGORITHM], options={'require':['exp','sub']})
        user = db.get(User, payload['sub'])
        if user is None or not user.active or user.role != payload.get('role'): raise ValueError('Account unavailable')
        return user
    except (jwt.PyJWTError, ValueError, KeyError):
        raise HTTPException(401, 'Invalid or expired session')

def only(user: User, *roles: str):
    if user.role not in roles: raise HTTPException(403, 'Permission denied')
