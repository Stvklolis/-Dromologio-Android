package gr.dromologio.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private interface TextAction { void accept(String value); }
    private Database db;
    private LinearLayout root;
    private long currentFolderId;
    private String currentFolderName="";
    private static final int REQ_LOCATION=41, CREATE_BACKUP=42, RESTORE_BACKUP=43, CREATE_REPORT_PDF=44, CREATE_REPORT_XLSX=45;
    private final SimpleDateFormat dateFmt=new SimpleDateFormat("dd/MM/yyyy HH:mm",Locale.getDefault());

    @Override public void onCreate(Bundle state) { super.onCreate(state); db=new Database(this); home(); }
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),0xFFDCE1E8);return d;}
    private void base(String title,String subtitle){
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(14),dp(18),dp(14));root.setBackgroundColor(0xFFF3F5F9);
        ScrollView scroll=new ScrollView(this);scroll.addView(root);setContentView(scroll);
        TextView heading=text(title,24,true,0xFF171B24);root.addView(heading);if(subtitle!=null)root.addView(text(subtitle,14,false,0xFF777F8B));space(18);
    }
    private TextView text(String s,int size,boolean bold,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private void space(int h){View v=new View(this);root.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    private Button button(String label,int color,Runnable action){Button b=new Button(this);b.setText(label);b.setTextSize(16);b.setTextColor(color==Color.WHITE?0xFF20242C:Color.WHITE);b.setAllCaps(false);b.setBackground(shape(color,18));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(62));p.bottomMargin=dp(12);root.addView(b,p);b.setOnClickListener(v->action.run());return b;}
    private void card(String title,String detail,Runnable action){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(16),dp(14),dp(16),dp(14));c.setBackground(shape(Color.WHITE,18));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);root.addView(c,p);c.addView(text(title,17,true,0xFF20242C));if(detail!=null)c.addView(text(detail,13,false,0xFF78808B));if(action!=null)c.setOnClickListener(v->action.run());}
    private void input(String title,String hint,TextAction done){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);new AlertDialog.Builder(this).setTitle(title).setView(e).setPositiveButton("Αποθήκευση",(d,w)->{String s=e.getText().toString().trim();if(!s.isEmpty())done.accept(s);}).setNegativeButton("Ακύρωση",null).show();}
    private void home(){base("ΔΡΟΜΟΛΟΓΙΟ","Καταγραφή αφίξεων και αναχωρήσεων");button("＋  Εισαγωγή Στοιχείων",0xFF2563EB,this::folders);button("⌕  Εύρεση Στοιχείων",0xFFFFFFFF,()->{dateSearch();});button("▣  Καταστήματα",0xFF0FA779,this::allStores);button("▤  Διαχείριση / Διαγραφή",0xFFFFFFFF,this::manage);button("▦  Αναφορά ημέρας",0xFF0F766E,this::reportDatePrompt);button("⇧  Αντίγραφο Ασφαλείας",0xFF5B63D8,this::backupMenu);}
    private boolean folderEditMode=false;
    private void folders(){
        base("Εισαγωγή Στοιχείων","Επιλέξτε φάκελο");
        LinearLayout top=new LinearLayout(this);top.setOrientation(LinearLayout.HORIZONTAL);top.setGravity(Gravity.CENTER_VERTICAL);
        TextView add=text("＋ Νέος φάκελος",15,true,0xFF2563EB);add.setPadding(dp(12),dp(10),dp(12),dp(10));add.setOnClickListener(v->input("Όνομα φακέλου","π.χ. ΔΡΟΜΟΛΟΓΙΟ 1",n->chooseFolderColor(n,0xFF2563EB,true,0)));top.addView(add,new LinearLayout.LayoutParams(0,-2,1));
        TextView edit=text(folderEditMode?"Τέλος":"Επεξεργασία",14,true,0xFF20242C);edit.setPadding(dp(14),dp(10),dp(14),dp(10));edit.setBackground(shape(0xFFE9EDF3,24));edit.setOnClickListener(v->{folderEditMode=!folderEditMode;folders();});top.addView(edit);root.addView(top);space(10);
        Cursor c=db.query("SELECT id,name,color FROM folders ORDER BY name",null);
        LinearLayout row=null;int column=0;
        while(c.moveToNext()){
            if(column==0){row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.bottomMargin=dp(12);root.addView(row,rp);}
            long id=c.getLong(0);String name=c.getString(1);int color=c.getInt(2);
            LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);tile.setGravity(Gravity.CENTER_VERTICAL);tile.setPadding(dp(18),dp(16),dp(12),dp(14));tile.setBackground(shape(color,22));
            ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.ic_folder);icon.setColorFilter(Color.WHITE);LinearLayout.LayoutParams iconParams=new LinearLayout.LayoutParams(dp(34),dp(34));tile.addView(icon,iconParams);
            TextView title=text(name,16,true,Color.WHITE);title.setMaxLines(2);title.setPadding(0,dp(8),0,dp(5));tile.addView(title);
            tile.addView(text(folderEditMode?"✎  Επεξεργασία":"›  Άνοιγμα",13,false,0xFFEAF2FF));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(126),1f);if(column==0)lp.rightMargin=dp(6);else lp.leftMargin=dp(6);row.addView(tile,lp);
            tile.setOnClickListener(v->{if(folderEditMode){folderOptions(id,name,color);}else{currentFolderId=id;currentFolderName=name;stores(id,name);}});
            tile.setOnLongClickListener(v->{folderOptions(id,name,color);return true;});
            column=(column+1)%2;
        }
        if(column==1 && row!=null){
            View emptyCell=new View(this);
            LinearLayout.LayoutParams emptyParams=new LinearLayout.LayoutParams(0,dp(126),1f);
            emptyParams.leftMargin=dp(6);
            row.addView(emptyCell,emptyParams);
        }
        c.close();button("←  Αρχική",0xFF64748B,this::home);
    }
    private void folderOptions(long id,String name,int color){
        new AlertDialog.Builder(this).setTitle(name).setItems(new String[]{"Αλλαγή χρώματος","Μετονομασία","Διαγραφή"},(d,w)->{
            if(w==0)chooseFolderColor(name,color,false,id);
            else if(w==1)input("Νέο όνομα φακέλου",name,n->{try{db.renameFolder(id,n);folders();}catch(Exception e){toast("Το όνομα χρησιμοποιείται ήδη.");}});
            else new AlertDialog.Builder(this).setMessage("Να διαγραφεί ο φάκελος και τα καταστήματα/καταγραφές του;").setPositiveButton("Διαγραφή",(x,y)->{db.deleteFolder(id);folders();}).setNegativeButton("Ακύρωση",null).show();
        }).show();
    }
    private void chooseFolderColor(String name,int initial,boolean create,long id){
        final String[] labels={"Μπλε","Πράσινο","Μωβ","Πορτοκαλί","Τιρκουάζ","Ροζ","Κόκκινο","Πετρόλ","Κίτρινο","Γκρι"};
        final int[] colors={0xFF2F6FED,0xFF0FA779,0xFF6254E8,0xFFF07818,0xFF0EA5B7,0xFFE13B8B,0xFFE04444,0xFF087F8C,0xFFE0A000,0xFF596579};
        String[] choices=Arrays.copyOf(labels,11);choices[10]="Προσαρμοσμένο χρώμα…";
        new AlertDialog.Builder(this).setTitle("Επιλέξτε χρώμα φακέλου").setItems(choices,(dialog,which)->{
            if(which==10){chooseCustomFolderColor(name,initial,create,id);return;}
            saveFolderColor(name,colors[which],create,id);
        }).setNegativeButton("Ακύρωση",null).show();
    }
    private void saveFolderColor(String name,int color,boolean create,long id){
        if(create){try{db.addFolder(name,color);}catch(Exception e){toast("Υπάρχει ήδη φάκελος με αυτό το όνομα.");}}
        else db.updateFolderColor(id,color);
        folders();
    }
    private void chooseCustomFolderColor(String name,int initial,boolean create,long id){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(18),dp(8),dp(18),dp(4));
        TextView preview=text("Προεπισκόπηση φακέλου",16,true,Color.WHITE);preview.setGravity(Gravity.CENTER);preview.setPadding(dp(10),dp(16),dp(10),dp(16));preview.setBackground(shape(initial,18));panel.addView(preview);
        SeekBar[] bars=new SeekBar[3];String[] labels={"Κόκκινο","Πράσινο","Μπλε"};int[] values={Color.red(initial),Color.green(initial),Color.blue(initial)};
        for(int i=0;i<3;i++){panel.addView(text(labels[i],13,true,0xFF30343B));bars[i]=new SeekBar(this);bars[i].setMax(255);bars[i].setProgress(values[i]);panel.addView(bars[i]);}
        Runnable update=()->preview.setBackground(shape(Color.rgb(bars[0].getProgress(),bars[1].getProgress(),bars[2].getProgress()),18));
        for(SeekBar bar:bars)bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar v,int p,boolean u){update.run();}public void onStartTrackingTouch(SeekBar v){}public void onStopTrackingTouch(SeekBar v){}});
        new AlertDialog.Builder(this).setTitle("Προσαρμοσμένο χρώμα").setView(panel).setPositiveButton("Αποθήκευση",(d,w)->saveFolderColor(name,Color.rgb(bars[0].getProgress(),bars[1].getProgress(),bars[2].getProgress()),create,id)).setNegativeButton("Ακύρωση",null).show();
    }
    private void stores(long folderId,String folder){
        base(folder,"Επιλέξτε κατάστημα");
        button("＋  Νέο κατάστημα",0xFF2563EB,()->input("Όνομα καταστήματος","Όνομα",n->chooseStoreColor(folderId,folder,n)));
        Cursor c=db.query("SELECT id,name,latitude,longitude,color FROM stores WHERE folder_id=? ORDER BY name",new String[]{String.valueOf(folderId)});
        while(c.moveToNext()){
            long id=c.getLong(0);String name=c.getString(1);boolean has=!c.isNull(2)&&!c.isNull(3);double lat=has?c.getDouble(2):0d,lon=has?c.getDouble(3):0d;int color=c.getInt(4);
            storeCard(folderId,id,name,folder,has,lat,lon,color,true);
        }
        c.close();button("←  Φάκελοι",0xFF64748B,this::folders);
    }
    private void chooseStoreColor(long folderId,String folder,String name){
        final String[] labels={"Μπλε","Πράσινο","Μωβ","Πορτοκαλί","Τιρκουάζ","Ροζ","Κόκκινο","Πετρόλ","Κίτρινο","Γκρι"};
        final int[] colors={0xFF2F6FED,0xFF0FA779,0xFF6254E8,0xFFF07818,0xFF0EA5B7,0xFFE13B8B,0xFFE04444,0xFF087F8C,0xFFE0A000,0xFF596579};
        new AlertDialog.Builder(this).setTitle("Χρώμα καταστήματος").setItems(labels,(d,w)->{try{db.addStore(folderId,name,colors[w]);stores(folderId,folder);}catch(Exception e){toast("Το κατάστημα υπάρχει ήδη σε αυτόν τον φάκελο.");}}).setNegativeButton("Ακύρωση",null).show();
    }
    private void storeCard(long folderId,long id,String name,String folder,boolean has,double lat,double lon,int color,boolean showMovement){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(16),dp(12),dp(16),dp(12));box.setBackground(shape(color,18));
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.bottomMargin=dp(10);root.addView(box,bp);
        TextView title=text("▣  "+name,17,true,Color.WHITE);box.addView(title);
        TextView detail=text(folder+" · "+(has?"Θέση αποθηκευμένη":"Χωρίς θέση GPS"),12,false,0xFFF0F4FA);detail.setPadding(0,dp(4),0,dp(8));box.addView(detail);
        title.setOnClickListener(v->openMaps(name,has,lat,lon));detail.setOnClickListener(v->openMaps(name,has,lat,lon));box.setOnClickListener(v->openMaps(name,has,lat,lon));
        if(showMovement){Button movement=new Button(this);movement.setText("Άφιξη / Αναχώρηση");movement.setAllCaps(false);movement.setTextColor(0xFF20242C);movement.setBackground(shape(Color.WHITE,14));box.addView(movement,new LinearLayout.LayoutParams(-1,dp(46)));movement.setOnClickListener(v->movement(id,name,folder));}
        box.setOnLongClickListener(v->{new AlertDialog.Builder(this).setTitle(name).setItems(new String[]{"Αλλαγή χρώματος","Μετονομασία","Διαγραφή"},(d,w)->{if(w==0)chooseExistingStoreColor(id,name,folder);else if(w==1)input("Νέο όνομα καταστήματος",name,n->{try{db.renameStore(id,n);stores(folderId,folder);}catch(Exception e){toast("Το όνομα χρησιμοποιείται ήδη.");}});else new AlertDialog.Builder(this).setMessage("Να διαγραφεί το κατάστημα και οι καταγραφές του;").setPositiveButton("Διαγραφή",(x,y)->{db.deleteStore(id);stores(currentFolderId,currentFolderName);}).setNegativeButton("Ακύρωση",null).show();}).show();return true;});
    }
    private void chooseExistingStoreColor(long id,String name,String folder){
        final String[] labels={"Μπλε","Πράσινο","Μωβ","Πορτοκαλί","Τιρκουάζ","Ροζ","Κόκκινο","Πετρόλ","Κίτρινο","Γκρι"};
        final int[] colors={0xFF2F6FED,0xFF0FA779,0xFF6254E8,0xFFF07818,0xFF0EA5B7,0xFFE13B8B,0xFFE04444,0xFF087F8C,0xFFE0A000,0xFF596579};
        new AlertDialog.Builder(this).setTitle("Αλλαγή χρώματος").setItems(labels,(d,w)->{db.updateStoreColor(id,colors[w]);stores(currentFolderId,currentFolderName);}).setNegativeButton("Ακύρωση",null).show();
    }
    private void openMaps(String name,boolean has,double lat,double lon){
        Uri uri=has?Uri.parse("google.navigation:q="+lat+","+lon):Uri.parse("https://www.google.com/maps/search/?api=1&query="+Uri.encode(name));
        Intent intent=new Intent(Intent.ACTION_VIEW,uri);intent.setPackage("com.google.android.apps.maps");
        try{startActivity(intent);}catch(Exception e){intent.setPackage(null);try{startActivity(intent);}catch(Exception ex){toast("Δεν βρέθηκε εφαρμογή χαρτών.");}}
    }
    private void movement(long id,String name,String folder){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(12),dp(8),dp(12),dp(4));
        panel.addView(text(name,18,true,0xFF20242C));panel.addView(text(dateFmt.format(new Date()),13,false,0xFF777F8B));
        LinearLayout actions=new LinearLayout(this);actions.setOrientation(LinearLayout.HORIZONTAL);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(64));ap.topMargin=dp(14);panel.addView(actions,ap);
        Button arrival=new Button(this);arrival.setText("Άφιξη");arrival.setAllCaps(false);arrival.setTextColor(Color.WHITE);arrival.setTextSize(17);arrival.setBackground(shape(0xFF16A36A,16));actions.addView(arrival,new LinearLayout.LayoutParams(0,-1,1));
        View gap=new View(this);actions.addView(gap,new LinearLayout.LayoutParams(dp(10),1));
        Button departure=new Button(this);departure.setText("Αναχώρηση");departure.setAllCaps(false);departure.setTextColor(Color.WHITE);departure.setTextSize(17);departure.setBackground(shape(0xFFED8A20,16));actions.addView(departure,new LinearLayout.LayoutParams(0,-1,1));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Επιλογή κίνησης").setView(panel).setNegativeButton("Ακύρωση",null).create();
        arrival.setOnClickListener(v->{dialog.dismiss();record(id,name,folder,"ΑΦΙΞΗ");});
        departure.setOnClickListener(v->{dialog.dismiss();record(id,name,folder,"ΑΝΑΧΩΡΗΣΗ");});
        dialog.show();
    }
    private void record(long id,String name,String folder,String type){
        if(!"ΑΦΙΞΗ".equals(type)){db.addRecord(id,name,folder,type,System.currentTimeMillis(),null,null);toast("Καταγράφηκε η αναχώρηση.");return;}
        Cursor saved=db.query("SELECT latitude,longitude FROM stores WHERE id=?",new String[]{String.valueOf(id)});
        boolean hasLocation=saved.moveToFirst()&&!saved.isNull(0)&&!saved.isNull(1);saved.close();
        if(hasLocation){db.addRecord(id,name,folder,"ΑΦΙΞΗ",System.currentTimeMillis(),null,null);toast("Καταγράφηκε η άφιξη. Υπάρχει ήδη αποθηκευμένη θέση.");return;}
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){pendingStoreId=id;pendingStoreName=name;pendingFolder=folder;requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},REQ_LOCATION);return;}
        captureLocation(id,name,folder);
    }
    private long pendingStoreId;private String pendingStoreName,pendingFolder;
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==REQ_LOCATION&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)captureLocation(pendingStoreId,pendingStoreName,pendingFolder);else toast("Χρειάζεται άδεια GPS για καταγραφή άφιξης.");}
    private void captureLocation(long id,String name,String folder){LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);Location best=null;try{if(lm.isProviderEnabled(LocationManager.GPS_PROVIDER))best=lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);}catch(SecurityException ignored){}
        if(best!=null){db.addRecord(id,name,folder,"ΑΦΙΞΗ",System.currentTimeMillis(),best.getLatitude(),best.getLongitude());toast("Καταγράφηκε η άφιξη και η θέση GPS.");return;}
        Toast.makeText(this,"Αναμονή για σήμα GPS…",Toast.LENGTH_LONG).show();try{lm.requestSingleUpdate(LocationManager.GPS_PROVIDER,new LocationListener(){public void onLocationChanged(Location l){db.addRecord(id,name,folder,"ΑΦΙΞΗ",System.currentTimeMillis(),l.getLatitude(),l.getLongitude());toast("Καταγράφηκε η άφιξη και η θέση GPS.");}public void onProviderDisabled(String p){toast("Ενεργοποιήστε το GPS.");}public void onProviderEnabled(String p){}public void onStatusChanged(String p,int s,Bundle b){}},null);}catch(Exception e){db.addRecord(id,name,folder,"ΑΦΙΞΗ",System.currentTimeMillis(),null,null);toast("Καταγράφηκε η άφιξη χωρίς θέση. Ελέγξτε το GPS.");}}
    private void dateSearch(){base("Εύρεση Στοιχείων","Αναζήτηση με βάση ημερομηνία");EditText date=new EditText(this);date.setSingleLine(true);date.setHint("Ημερομηνία: dd/MM/yyyy");date.setText(new SimpleDateFormat("dd/MM/yyyy",Locale.getDefault()).format(new Date()));root.addView(date);Spinner sp=new Spinner(this);ArrayList<String> names=new ArrayList<>();names.add("Όλοι οι φάκελοι");Cursor f=db.query("SELECT name FROM folders ORDER BY name",null);while(f.moveToNext())names.add(f.getString(0));f.close();sp.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names));root.addView(sp);button("⌕  Αναζήτηση",0xFF2563EB,()->showSearch(date.getText().toString().trim(),sp.getSelectedItem().toString()));button("←  Αρχική",0xFF64748B,this::home);}
    private void showSearch(String date,String folder){base("Αποτελέσματα","Ημερομηνία: "+date);try{java.util.Date parsed=new SimpleDateFormat("dd/MM/yyyy",Locale.getDefault()).parse(date);Calendar cal=Calendar.getInstance();cal.setTime(parsed);cal.set(Calendar.HOUR_OF_DAY,0);cal.set(Calendar.MINUTE,0);cal.set(Calendar.SECOND,0);long from=cal.getTimeInMillis();cal.add(Calendar.DAY_OF_MONTH,1);long to=cal.getTimeInMillis();String sql="SELECT id,store_name,folder_name,type,timestamp FROM records WHERE timestamp>=? AND timestamp<?";ArrayList<String> args=new ArrayList<>(Arrays.asList(String.valueOf(from),String.valueOf(to)));if(!"Όλοι οι φάκελοι".equals(folder)){sql+=" AND folder_name=?";args.add(folder);}sql+=" ORDER BY timestamp DESC";Cursor c=db.query(sql,args.toArray(new String[0]));int count=c.getCount();while(c.moveToNext()){String storeName=c.getString(1),folderName=c.getString(2),type=c.getString(3);long timestamp=c.getLong(4);card(storeName+" · "+type,folderName+" · "+dateFmt.format(new Date(timestamp)),()->new AlertDialog.Builder(this).setTitle(storeName).setMessage(folderName+"\n"+type+"\n"+dateFmt.format(new Date(timestamp))).setPositiveButton("OK",null).show());}if(count==0)root.addView(text("Δεν βρέθηκαν εγγραφές.",15,false,0xFF777777));c.close();}catch(Exception e){toast("Μη έγκυρη ημερομηνία. Χρησιμοποιήστε dd/MM/yyyy.");}button("←  Αναζήτηση",0xFF64748B,this::dateSearch);}
    private void allStores(){base("Καταστήματα","Όλα τα αποθηκευμένα σημεία");EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Αναζήτηση καταστήματος…");root.addView(search);button("⌕  Φιλτράρισμα",0xFF2563EB,()->{allStoresFiltered(search.getText().toString());});showStores("");button("←  Αρχική",0xFF64748B,this::home);}
    private void allStoresFiltered(String filter){base("Καταστήματα","Αποτελέσματα αναζήτησης");showStores(filter);button("←  Αρχική",0xFF64748B,this::home);}
    private void showStores(String filter){Cursor c=db.query("SELECT s.id,s.name,s.latitude,s.longitude,f.name,s.color,s.folder_id FROM stores s JOIN folders f ON f.id=s.folder_id ORDER BY s.name",null);int count=0;while(c.moveToNext()){long id=c.getLong(0);String name=c.getString(1),folder=c.getString(4);if(!name.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT)))continue;boolean has=!c.isNull(2)&&!c.isNull(3);double lat=has?c.getDouble(2):0d,lon=has?c.getDouble(3):0d;int color=c.getInt(5);long folderId=c.getLong(6);count++;storeCard(folderId,id,name,folder,has,lat,lon,color,false);}c.close();if(count==0)root.addView(text("Δεν βρέθηκαν καταστήματα.",15,false,0xFF777777));}
    private void manage(){base("Διαχείριση / Διαγραφή","Όλες οι εγγραφές");Cursor c=db.query("SELECT id,store_name,folder_name,type,timestamp FROM records ORDER BY timestamp DESC",null);root.addView(text(c.getCount()+" εγγραφές συνολικά",15,false,0xFF777777));while(c.moveToNext()){long id=c.getLong(0);String n=c.getString(1),f=c.getString(2),t=c.getString(3),dt=dateFmt.format(new Date(c.getLong(4)));card(n+" · "+t,f+" · "+dt,()->new AlertDialog.Builder(this).setTitle("Διαγραφή εγγραφής;").setMessage(n+"\n"+dt).setPositiveButton("Διαγραφή",(d,w)->{db.deleteRecord(id);manage();}).setNegativeButton("Ακύρωση",null).show());}c.close();button("←  Αρχική",0xFF64748B,this::home);}
    private void backupMenu(){new AlertDialog.Builder(this).setTitle("Αντίγραφο ασφαλείας").setItems(new String[]{"Δημιουργία αντιγράφου ZIP","Επαναφορά από αντίγραφο ZIP"},(d,w)->{if(w==0){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/zip");i.putExtra(Intent.EXTRA_TITLE,"Dromologio-Backup.zip");startActivityForResult(i,CREATE_BACKUP);}else{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("application/zip");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,RESTORE_BACKUP);}}).show();}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null)return;try{if(request==CREATE_BACKUP)exportBackup(data.getData());if(request==CREATE_REPORT_PDF)exportDailyPdf(data.getData());if(request==CREATE_REPORT_XLSX)exportDailyXlsx(data.getData());if(request==RESTORE_BACKUP)new AlertDialog.Builder(this).setTitle("Επαναφορά αντιγράφου").setMessage("Θέλετε να αντικατασταθούν τα υπάρχοντα δεδομένα; Επιλέξτε Ναι για αντικατάσταση ή Όχι για ακύρωση.").setPositiveButton("Ναι, αντικατάσταση",(d,w)->importBackup(data.getData())).setNegativeButton("Όχι",null).show();}catch(Exception e){toast("Σφάλμα αρχείου: "+e.getMessage());}}
    private void exportBackup(Uri uri)throws Exception{try(java.util.zip.ZipOutputStream z=new java.util.zip.ZipOutputStream(getContentResolver().openOutputStream(uri));FileInputStream in=new FileInputStream(getDatabasePath("dromologio.db"))){z.putNextEntry(new java.util.zip.ZipEntry("dromologio.db"));byte[] b=new byte[8192];int n;while((n=in.read(b))>0)z.write(b,0,n);z.closeEntry();}toast("Το αντίγραφο ZIP δημιουργήθηκε.");}
    private void importBackup(Uri uri){try{File tmp=new File(getCacheDir(),"restore.zip");try(InputStream in=getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(tmp)){byte[] b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);}File dbFile=getDatabasePath("dromologio.db");File candidate=new File(getCacheDir(),"restored.db");try(java.util.zip.ZipInputStream z=new java.util.zip.ZipInputStream(new FileInputStream(tmp))){java.util.zip.ZipEntry e=z.getNextEntry();if(e==null||!"dromologio.db".equals(e.getName()))throw new IOException("Μη έγκυρο αντίγραφο");try(FileOutputStream out=new FileOutputStream(candidate)){byte[] b=new byte[8192];int n;while((n=z.read(b))>0)out.write(b,0,n);}}db.close();if(!candidate.renameTo(dbFile)){try(InputStream in=new FileInputStream(candidate);OutputStream out=new FileOutputStream(dbFile)){byte[] b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);}}db=new Database(this);toast("Η επαναφορά ολοκληρώθηκε.");home();}catch(Exception e){toast("Αποτυχία επαναφοράς: "+e.getMessage());}}

    private static final class ReportEntry {
        final long storeId, timestamp;
        final String store, folder, type;
        long durationMillis;
        ReportEntry(long id,String n,String f,String t,long time){storeId=id;store=n;folder=f;type=t;timestamp=time;}
    }
    private String reportDate="";
    private List<ReportEntry> buildDailyReport(String date)throws Exception{
        java.util.Date parsed=new SimpleDateFormat("dd/MM/yyyy",Locale.getDefault()).parse(date);
        Calendar cal=Calendar.getInstance();cal.setTime(parsed);cal.set(Calendar.HOUR_OF_DAY,0);cal.set(Calendar.MINUTE,0);cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0);
        long from=cal.getTimeInMillis();cal.add(Calendar.DAY_OF_MONTH,1);long to=cal.getTimeInMillis();
        Cursor c=db.query("SELECT store_id,store_name,folder_name,type,timestamp FROM records WHERE timestamp>=? AND timestamp<? ORDER BY timestamp ASC",new String[]{String.valueOf(from),String.valueOf(to)});
        ArrayList<ReportEntry> entries=new ArrayList<>();HashMap<Long,Long> arrivals=new HashMap<>();
        long total=0;
        while(c.moveToNext()){
            ReportEntry e=new ReportEntry(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getLong(4));
            if("ΑΦΙΞΗ".equals(e.type))arrivals.put(e.storeId,e.timestamp);
            else if("ΑΝΑΧΩΡΗΣΗ".equals(e.type)&&arrivals.containsKey(e.storeId)){
                e.durationMillis=Math.max(0,e.timestamp-arrivals.remove(e.storeId));total+=e.durationMillis;
            }
            entries.add(e);
        }
        c.close();
        // Keep unmatched arrivals visible; their duration is reported as pending.
        return entries;
    }
    private String durationText(long millis){
        if(millis<=0)return "—";
        long minutes=millis/60000;return (minutes/60)+" ώ. "+(minutes%60)+" λεπ.";
    }
    private void reportDatePrompt(){
        input("Αναφορά ημέρας","Ημερομηνία dd/MM/yyyy",date->{
            try{SimpleDateFormat parser=new SimpleDateFormat("dd/MM/yyyy",Locale.getDefault());parser.setLenient(false);parser.parse(date);reportDate=date;showDailyReport();}
            catch(Exception e){toast("Μη έγκυρη ημερομηνία. Χρησιμοποιήστε dd/MM/yyyy.");}
        });
    }
    private void showDailyReport(){
        try{
            List<ReportEntry> entries=buildDailyReport(reportDate);
            base("Αναφορά ημέρας",reportDate);
            if(entries.isEmpty())root.addView(text("Δεν υπάρχουν καταγραφές για αυτή την ημερομηνία.",15,false,0xFF777F8B));
            long total=0;HashMap<Long,Long> arrivals=new HashMap<>();
            for(ReportEntry e:entries){
                String detail=e.folder+" · "+dateFmt.format(new Date(e.timestamp));
                if("ΑΦΙΞΗ".equals(e.type))arrivals.put(e.storeId,e.timestamp);
                else if(arrivals.containsKey(e.storeId)){long duration=e.timestamp-arrivals.remove(e.storeId);total+=duration;detail+=" · Παραμονή: "+durationText(duration);}
                card(e.store+" · "+e.type,detail,null);
            }
            long open=arrivals.size();
            space(8);card("Συνολική διάρκεια παραμονής",durationText(total),null);
            if(open>0)root.addView(text(open+" άφιξη/αφίξεις χωρίς αντίστοιχη αναχώρηση.",13,false,0xFF9A5B12));
            button("Εξαγωγή PDF",0xFFB91C1C,()->createReportFile(CREATE_REPORT_PDF));
            button("Εξαγωγή Excel (.xlsx)",0xFF16834A,()->createReportFile(CREATE_REPORT_XLSX));
            button("←  Αρχική",0xFF64748B,this::home);
        }catch(Exception e){toast("Δεν ήταν δυνατή η δημιουργία αναφοράς.");}
    }
    private void createReportFile(int request){
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);
        if(request==CREATE_REPORT_PDF){i.setType("application/pdf");i.putExtra(Intent.EXTRA_TITLE,"Dromologio-"+reportDate.replace('/','-')+".pdf");}
        else{i.setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");i.putExtra(Intent.EXTRA_TITLE,"Dromologio-"+reportDate.replace('/','-')+".xlsx");}
        startActivityForResult(i,request);
    }
    private String xml(String value){
        return value.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;");
    }
    private void exportDailyPdf(Uri uri){
        android.graphics.pdf.PdfDocument pdf=new android.graphics.pdf.PdfDocument();
        android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);paint.setTextSize(11);
        try{
            List<ReportEntry> entries=buildDailyReport(reportDate);int pageNo=1,y=55;
            android.graphics.pdf.PdfDocument.Page page=pdf.startPage(new android.graphics.pdf.PdfDocument.PageInfo.Builder(595,842,pageNo).create());
            android.graphics.Canvas canvas=page.getCanvas();paint.setTextSize(18);paint.setTypeface(android.graphics.Typeface.create("sans-serif",1));canvas.drawText("DROMOLOGIO - DAILY REPORT",36,y,paint);
            y+=28;paint.setTextSize(12);paint.setTypeface(android.graphics.Typeface.DEFAULT);canvas.drawText("Date: "+reportDate,36,y,paint);y+=28;
            canvas.drawText("Time       Store                         Folder             Event       Stay",36,y,paint);y+=18;
            HashMap<Long,Long> arrivals=new HashMap<>();long total=0;
            for(ReportEntry e:entries){
                String stay="";
                if("ΑΦΙΞΗ".equals(e.type))arrivals.put(e.storeId,e.timestamp);
                else if(arrivals.containsKey(e.storeId)){long duration=e.timestamp-arrivals.remove(e.storeId);total+=duration;stay=durationText(duration);}
                String line=new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date(e.timestamp))+"   "+e.store+"   "+e.folder+"   "+e.type+"   "+stay;
                if(y>800){pdf.finishPage(page);pageNo++;page=pdf.startPage(new android.graphics.pdf.PdfDocument.PageInfo.Builder(595,842,pageNo).create());canvas=page.getCanvas();y=45;}
                canvas.drawText(line.length()>92?line.substring(0,92):line,36,y,paint);y+=18;
            }
            y+=22;paint.setTypeface(android.graphics.Typeface.create("sans-serif",1));canvas.drawText("Total stay time: "+durationText(total),36,y,paint);
            pdf.finishPage(page);
            try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException("Cannot open destination");pdf.writeTo(out);}
            toast("Το PDF δημιουργήθηκε.");
        }catch(Exception e){toast("Σφάλμα δημιουργίας PDF: "+e.getMessage());}finally{pdf.close();}
    }
    private void zipText(java.util.zip.ZipOutputStream zip,String path,String content)throws IOException{
        zip.putNextEntry(new java.util.zip.ZipEntry(path));zip.write(content.getBytes(java.nio.charset.StandardCharsets.UTF_8));zip.closeEntry();
    }
    private void exportDailyXlsx(Uri uri){
        try{
            List<ReportEntry> entries=buildDailyReport(reportDate);StringBuilder sheet=new StringBuilder();
            sheet.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");
            int row=1;String[] headers={"Ώρα","Κατάστημα","Φάκελος","Κίνηση","Διάρκεια παραμονής"};
            sheetRow(sheet,row++,headers);
            HashMap<Long,Long> arrivals=new HashMap<>();long total=0;
            for(ReportEntry e:entries){
                String stay="";
                if("ΑΦΙΞΗ".equals(e.type))arrivals.put(e.storeId,e.timestamp);
                else if(arrivals.containsKey(e.storeId)){long duration=e.timestamp-arrivals.remove(e.storeId);total+=duration;stay=durationText(duration);}
                sheetRow(sheet,row++,new String[]{new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date(e.timestamp)),e.store,e.folder,e.type,stay});
            }
            sheetRow(sheet,row,new String[]{"","","","Συνολική διάρκεια",durationText(total)});
            sheet.append("</sheetData></worksheet>");
            try(OutputStream raw=getContentResolver().openOutputStream(uri)){
                if(raw==null)throw new IOException("Cannot open destination");
                java.util.zip.ZipOutputStream zip=new java.util.zip.ZipOutputStream(raw);
                zipText(zip,"[Content_Types].xml","<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/></Types>");
                zipText(zip,"_rels/.rels","<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
                zipText(zip,"xl/workbook.xml","<?xml version=\"1.0\" encoding=\"UTF-8\"?><workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets><sheet name=\"Αναφορά ημέρας\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
                zipText(zip,"xl/_rels/workbook.xml.rels","<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/></Relationships>");
                zipText(zip,"xl/worksheets/sheet1.xml",sheet.toString());zip.finish();zip.close();
            }
            toast("Το αρχείο Excel δημιουργήθηκε.");
        }catch(Exception e){toast("Σφάλμα δημιουργίας Excel: "+e.getMessage());}
    }
    private void sheetRow(StringBuilder out,int row,String[] values){
        out.append("<row r=\"").append(row).append("\">");
        for(int i=0;i<values.length;i++){
            String col="";int n=i+1;while(n>0){int rem=(n-1)%26;col=(char)('A'+rem)+col;n=(n-1)/26;}
            out.append("<c r=\"").append(col).append(row).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">").append(xml(values[i])).append("</t></is></c>");
        }
        out.append("</row>");
    }

    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    @Override protected void onDestroy(){if(db!=null)db.close();super.onDestroy();}
}
