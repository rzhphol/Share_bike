const fs=require('fs');
const names=['USER_ID','COM_ID','START_TIME','START_LNG','START_LAT','END_TIME','END_LNG','END_LAT'];
const trips=[
['U001','COM_A','07:30',102.698,25.052,'07:42',102.711,25.043],
['U002','COM_B','07:45',102.721,25.038,'08:03',102.737,25.047],
['U003','COM_A','08:00',102.707,25.063,'08:15',102.722,25.050],
['U004','COM_C','08:10',102.687,25.045,'08:32',102.711,25.036],
['U005','COM_B','08:25',102.730,25.025,'08:39',102.719,25.038],
['U006','COM_A','09:00',102.712,25.040,'09:12',102.700,25.050],
['U007','COM_C','10:15',102.749,25.060,'10:33',102.732,25.048],
['U008','COM_B','11:30',102.693,25.059,'11:40',102.701,25.052],
['U009','COM_A','12:05',102.718,25.039,'12:21',102.734,25.029],
['U010','COM_C','13:20',102.726,25.065,'13:45',102.704,25.048],
['U001','COM_A','14:10',102.711,25.043,'14:23',102.698,25.052],
['U002','COM_B','15:30',102.737,25.047,'15:49',102.721,25.038],
['U003','COM_A','16:00',102.722,25.050,'16:17',102.707,25.063],
['U004','COM_C','16:20',102.711,25.036,'16:43',102.687,25.045],
['U005','COM_B','16:40',102.719,25.038,'16:55',102.730,25.025],
['U006','COM_A','16:50',102.700,25.050,'17:02',102.712,25.040]
];
const rows=trips.map(t=>t.map((v,i)=>i===2||i===5?'2026-12-14 '+v+':00':v));
fs.writeFileSync('data/rides-demo.csv',names.join(',')+'\r\n'+rows.map(t=>t.join(',')).join('\r\n')+'\r\n','utf8');
const ddl=`CREATE TABLE IF NOT EXISTS ride_orders (
 user_id VARCHAR(64) NOT NULL, com_id VARCHAR(64) NOT NULL,
 start_time TIMESTAMP NOT NULL,start_lng DOUBLE PRECISION NOT NULL,start_lat DOUBLE PRECISION NOT NULL,
 end_time TIMESTAMP NOT NULL,end_lng DOUBLE PRECISION NOT NULL,end_lat DOUBLE PRECISION NOT NULL,
 PRIMARY KEY(user_id,com_id,start_time),CHECK(end_time>start_time),
 CHECK(start_lng BETWEEN -180 AND 180 AND end_lng BETWEEN -180 AND 180),
 CHECK(start_lat BETWEEN -90 AND 90 AND end_lat BETWEEN -90 AND 90)
);`;
const values=rows.map(r=>'('+r.map(v=>typeof v==='number'?v:"'"+v+"'").join(',')+')').join(',\n');
const sql='BEGIN;\n'+ddl+'\nINSERT INTO ride_orders VALUES\n'+values+'\nON CONFLICT DO NOTHING;\nDELETE FROM bikes;\nUPDATE regions SET exist=0;\nCOMMIT;\n';
fs.writeFileSync('deploy/replace-with-rides.sql',sql);
fs.writeFileSync('data/ride-orders-schema.sql',ddl+'\n');
console.log('Generated 16 synthetic ride records with 8 columns');
