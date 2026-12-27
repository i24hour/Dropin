"""Exercise the MediaStore selection against local SQLite fixtures."""
import sqlite3, pathlib, re
s = pathlib.Path('app/src/main/java/app/droppin/Latest.java').read_text()
patterns = re.findall('"([^"]+)"',s.split('prefixes = {')[1].split('};')[0])
predicate = s.split('where.append("(')[1].split('"')[0]
where = " OR ".join(["("+predicate]*len(patterns))
args = [p+'%' for p in patterns for _ in range(2)]
filters = re.search(r'"(is_pending[^"]+)"',s)[1]
order = re.search(r'"(date_added[^"]+)"',s)[1]
query = f"SELECT _id FROM images WHERE {filters}{where}) ORDER BY {order}"
db=sqlite3.connect(':memory:')
db.execute('CREATE TABLE images(_id, date_added, _display_name, bucket_display_name, is_pending, is_trashed, _size)')
def add(i, name, folder='Camera', pending=0, trash=0, size=200):
    db.execute('INSERT INTO images VALUES(?,?,?,?,?,?,?)',(i,i,name,folder,pending,trash,size))
def first():
    return db.execute(query,args).fetchone()
add(1,'IMG_1.jpg')
assert first() is None
add(2,'Screenshot_2.png')
add(3,'IMG_3.jpg')
assert first()==(2,)
add(4,'4.jpg','Screenshots')
add(5,'Screenshot_5.png',pending=1)
add(6,'Screenshot_6.png',trash=1)
add(7,'Screenshot_7.png',size=0)
assert first()==(4,)
db.execute('UPDATE images SET is_pending=0 WHERE _id=5')
assert first()==(5,)
print('Lookup tests passed')
