package gr.dromologio.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public final class Database extends SQLiteOpenHelper {
    public Database(Context context) { super(context, "dromologio.db", null, 3); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE folders(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL UNIQUE, color INTEGER NOT NULL DEFAULT -14575886)");
        db.execSQL("CREATE TABLE stores(id INTEGER PRIMARY KEY AUTOINCREMENT, folder_id INTEGER NOT NULL, name TEXT NOT NULL, latitude REAL, longitude REAL, color INTEGER NOT NULL DEFAULT -14575886, UNIQUE(folder_id,name), FOREIGN KEY(folder_id) REFERENCES folders(id) ON DELETE CASCADE)");
        db.execSQL("CREATE TABLE records(id INTEGER PRIMARY KEY AUTOINCREMENT, store_id INTEGER NOT NULL, store_name TEXT NOT NULL, folder_name TEXT NOT NULL, type TEXT NOT NULL, timestamp INTEGER NOT NULL, latitude REAL, longitude REAL)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) { if (oldVersion < 2) db.execSQL("ALTER TABLE folders ADD COLUMN color INTEGER NOT NULL DEFAULT -14575886"); if (oldVersion < 3) db.execSQL("ALTER TABLE stores ADD COLUMN color INTEGER NOT NULL DEFAULT -14575886"); }
    public Cursor query(String sql, String[] args) { return getReadableDatabase().rawQuery(sql, args); }
    public long addFolder(String name, int color) { ContentValues v=new ContentValues(); v.put("name",name.trim()); v.put("color",color); return getWritableDatabase().insert("folders",null,v); }
    public void updateFolderColor(long id, int color) { ContentValues v=new ContentValues(); v.put("color",color); getWritableDatabase().update("folders",v,"id=?",new String[]{String.valueOf(id)}); }
    public long addStore(long folderId,String name) { return addStore(folderId,name,-14575886); }\n    public long addStore(long folderId,String name,int color) { ContentValues v=new ContentValues(); v.put("folder_id",folderId); v.put("name",name.trim()); v.put("color",color); return getWritableDatabase().insert("stores",null,v); }\n    public void updateStoreColor(long id,int color) { ContentValues v=new ContentValues(); v.put("color",color); getWritableDatabase().update("stores",v,"id=?",new String[]{String.valueOf(id)}); }
    public void renameFolder(long id,String name) { ContentValues v=new ContentValues(); v.put("name",name.trim()); getWritableDatabase().update("folders",v,"id=?",new String[]{String.valueOf(id)}); }
    public void renameStore(long id,String name) { ContentValues v=new ContentValues(); v.put("name",name.trim()); getWritableDatabase().update("stores",v,"id=?",new String[]{String.valueOf(id)}); }
    public void deleteFolder(long id) { SQLiteDatabase db=getWritableDatabase(); db.beginTransaction(); try { db.delete("records","store_id IN (SELECT id FROM stores WHERE folder_id=?)",new String[]{String.valueOf(id)}); db.delete("stores","folder_id=?",new String[]{String.valueOf(id)}); db.delete("folders","id=?",new String[]{String.valueOf(id)}); db.setTransactionSuccessful(); } finally { db.endTransaction(); } }
    public void deleteStore(long id) { SQLiteDatabase db=getWritableDatabase(); db.delete("records","store_id=?",new String[]{String.valueOf(id)}); db.delete("stores","id=?",new String[]{String.valueOf(id)}); }
    public void addRecord(long storeId,String storeName,String folderName,String type,long time,Double lat,Double lon) {
        SQLiteDatabase db=getWritableDatabase(); ContentValues r=new ContentValues(); r.put("store_id",storeId); r.put("store_name",storeName); r.put("folder_name",folderName); r.put("type",type); r.put("timestamp",time); if(lat!=null)r.put("latitude",lat); if(lon!=null)r.put("longitude",lon); db.insert("records",null,r);
        if("ΑΦΙΞΗ".equals(type) && lat!=null && lon!=null) { ContentValues s=new ContentValues(); s.put("latitude",lat); s.put("longitude",lon); db.update("stores",s,"id=? AND latitude IS NULL AND longitude IS NULL",new String[]{String.valueOf(storeId)}); }
    }
    public void deleteRecord(long id) { getWritableDatabase().delete("records","id=?",new String[]{String.valueOf(id)}); }
}
