package com.jinbooks;

import com.jinbooks.entity.book.dto.*;
import com.jinbooks.entity.voucher.dto.*;
import com.jinbooks.persistence.service.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import java.sql.*;
import java.nio.file.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;

// One local, opt-in, read-only ERP source. No HTTP write endpoint.
@Component @EnableScheduling @RequiredArgsConstructor
@ConditionalOnProperty(name="local.erp.enabled",havingValue="true")
public class ErpBridge {
    final JdbcTemplate db;
    final TransactionTemplate tx;
    final BookService books;
    final BookSubjectService subjects;
    final VoucherService vouchers;
    final ObjectMapper json;
    private final Path root=Path.of(System.getProperty("user.home"),"jin-local");
    static final String NAME="联动演示商贸";
    static final Map<String,String> MAP=Map.ofEntries(
        Map.entry("库存商品","1405"),Map.entry("原材料","1403"),
        Map.entry("应付账款-暂估库存","220202"),Map.entry("应付账款","220201"),
        Map.entry("应付账款-供应商款","220201"),Map.entry("应收账款","1122"),
        Map.entry("生产成本-库存调整","5001"),Map.entry("销售商品成本","6401"),
        Map.entry("销售商品收入","6001"),Map.entry("进项税额","22210101"),
        Map.entry("销项税额","22210102"),Map.entry("应交增值税","22210103"));
    record Line(String date,String account,String currency,String party,BigDecimal debit,BigDecimal credit){}
    private String one(String sql,Object...args){
        var a=db.queryForList(sql,String.class,args);
        if(a.size()>1)throw new IllegalStateException("匹配不唯一");
        return a.isEmpty()?null:a.get(0);
    }
    private void child(String b,String parent,String code,String name){
        String id=one("select id from jbx_book_subject where book_id=? and code=? and deleted='n'",b,parent);
        var d=new SubjectChangeDto();
        d.setName(name);d.setBookId(b);d.setParentId(Objects.requireNonNull(id));d.setCategory(2);
        d.setCode(code);d.setDirection("2");d.setStatus(1);d.setIsCash(0);d.setAuxiliary("[]");
        if(subjects.save(d).getCode()!=0)throw new IllegalStateException("创建明细科目失败");
    }
    private String initBook(){
        String b=one("select book_id from erp_import_config where id=1");
        if(b==null){
            var d=new BookChangeDto();d.setName(NAME);d.setCompanyName(NAME);d.setStandardId("1");
            d.setEnableDate(YearMonth.now(ZoneId.of("Asia/Shanghai")));d.setVatType(0);
            d.setVoucherReviewed(1);d.setIndustry(2);d.setStatus(1);
            if(books.save(d).getCode()!=0)throw new IllegalStateException("新建账套失败");
            b=d.getId();
            child(b,"2202","220201","供应商应付");child(b,"2202","220202","暂估库存");
            child(b,"222101","22210101","进项税额");child(b,"222101","22210102","销项税额");
            child(b,"222101","22210103","其他增值税");
            db.update("insert into jbx_permission_book(id,user_id,book_id,created_by,created_date,deleted) values(uuid(),'1',?,'1',now(),'n')",b);
            db.update("insert into erp_import_config(id,book_id) values(1,?)",b);
        }
        if(!NAME.equals(one("select company_name from jbx_book where id=? and deleted='n' and status=1",b)))throw new IllegalStateException("账套已变更");
        return b;
    }
    private VoucherItemAuxiliaryDto customer(String book,String party){
        if(party==null||party.isBlank())throw new IllegalArgumentException("缺少客户");
        String id=one("select id from jbx_assist_acc where book_id=? and assist_type='2' and assist_name=? and deleted='n'",book,party);
        if(id==null){
            id=UUID.randomUUID().toString();
            db.update("insert into jbx_assist_acc(id,book_id,assist_type,assist_code,assist_name,status,created_by,created_date) values(?,?,'2',?,?,'n','1',now())",id,book,"E"+id.substring(0,12),party);
        }
        return VoucherItemAuxiliaryDto.builder().id("2").label("客户").value(List.of(
            VoucherItemAuxiliaryDto.BooksVoucherItemAuxiliaryValue.builder().label(party).value(id).build())).build();
    }
    private void generate(String book,String key,List<Line> lines,String snapshot){
        String term=one("select config_value from jbx_config where book_id=? and config_key='sys.payment.term.current' for update",book);
        if(one("select voucher_id from erp_import where source_key=?",key)!=null)return;
        String date=lines.get(0).date();
        if(!date.substring(0,7).equals(term))throw new IllegalArgumentException("账期不一致 "+term);
        var d=new VoucherChangeDto();d.setCompanyName(NAME);d.setBookId(book);d.setStatus("draft");
        d.setReceiptNum(0);d.setVoucherDate(java.sql.Date.valueOf(date));d.setWordHead("记");d.setWordNum(1);
        d.setRemark("ERP "+key);d.setCarryForward("n");
        BigDecimal debit=BigDecimal.ZERO,credit=BigDecimal.ZERO;
        var items=new ArrayList<VoucherItemChangeDto>();
        for(Line l:lines){
            if(!date.equals(l.date())||!"CNY".equals(l.currency()))throw new IllegalArgumentException("多日期或非人民币");
            String code=MAP.get(l.account());
            if(code==null)throw new IllegalArgumentException("未映射 "+l.account());
            var sub=db.queryForMap("select id,name from jbx_book_subject where book_id=? and code=? and deleted='n' and status=1",book,code);
            var i=new VoucherItemChangeDto();
            i.setSubjectCode(code);i.setDetailedSubjectCode(code);i.setSubjectId(sub.get("id").toString());
            i.setSubjectName(code+"-"+sub.get("name"));i.setSubjectBalance(BigDecimal.ZERO);
            i.setAuxiliary(code.equals("1122")?List.of(customer(book,l.party())):List.of());
            i.setSummary("ERP "+key+" "+l.account()+(l.party()==null?"":" "+l.party()));
            BigDecimal net=l.debit().subtract(l.credit()).setScale(2);
            if(net.signum()==0)continue;
            i.setDebitAmount(net.max(BigDecimal.ZERO));i.setCreditAmount(net.negate().max(BigDecimal.ZERO));
            debit=debit.add(i.getDebitAmount());credit=credit.add(i.getCreditAmount());items.add(i);
        }
        if(debit.signum()<=0||debit.compareTo(credit)!=0)throw new IllegalArgumentException("借贷异常");
        d.setItems(items);d.setDebitAmount(debit);d.setCreditAmount(credit);
        var result=vouchers.save(d);
        if(result.getCode()!=0)throw new IllegalStateException(result.getMessage());
        db.update("update jbx_voucher set created_by='erp-bridge' where id=?",result.getData());
        db.update("insert into erp_import(source_key,book_id,voucher_id,snapshot) values(?,?,?,?)",key,book,result.getData(),snapshot);
    }
    @Scheduled(initialDelay=3000,fixedDelay=10000)
    public void sync(){
        var warnings=new ArrayList<String>();
        var report=new LinkedHashMap<String,Object>();
        report.put("checked",LocalDateTime.now().toString());report.put("warnings",warnings);
        try {
            var docs=new LinkedHashMap<String,List<Line>>();
            String url="jdbc:mysql://127.0.0.1:13356/"+Files.readString(root.resolve("dbname")).trim()+"?connectTimeout=3000&socketTimeout=8000&useSSL=false&characterEncoding=UTF-8";
            try(var conn=DriverManager.getConnection(url,"jb_read",Files.readString(root.resolve("reader")).trim());
                var q=conn.createStatement();var r=q.executeQuery("select * from jb_gl where cancelled=0 order by dt,kind,ref,entry_id")){
                while(r.next()){
                    String key=r.getString("kind")+"/"+r.getString("ref");
                    docs.computeIfAbsent(key,k->new ArrayList<>()).add(new Line(r.getString("dt"),r.getString("account"),r.getString("currency"),r.getString("party"),r.getBigDecimal("debit"),r.getBigDecimal("credit")));
                }
            }
            String b=tx.execute(s->initBook());
            report.put("book",b);report.put("sources",docs.size());
            var previous=new HashMap<String,String>();
            db.query("select e.source_key,e.snapshot,v.deleted,v.status from erp_import e left join jbx_voucher v on e.voucher_id=v.id where e.book_id=?",r->{
                var k=r.getString(1);previous.put(k,r.getString(2));
                if(!docs.containsKey(k))warnings.add(k+" 源单撤销或缺失，请核对并手工冲销");
                if(!"n".equals(r.getString(3))||"cancelled".equals(r.getString(4)))warnings.add(k+" 目标凭证已移除");
            },b);
            for(var entry:docs.entrySet()){
                var key=entry.getKey();
                String snapshot=json.writeValueAsString(entry.getValue());
                if(previous.containsKey(key)){
                    if(!previous.get(key).equals(snapshot))warnings.add(key+" 源分录变化，需复核");
                    continue;
                }
                try{ tx.executeWithoutResult(s->generate(b,key,entry.getValue(),snapshot)); }
                catch(Exception e){warnings.add(key+" "+e.getMessage());}
            }
            report.put("vouchers",db.queryForList("select e.source_key,v.word,v.status,v.debit_amount,v.credit_amount from erp_import e join jbx_voucher v on e.voucher_id=v.id where e.book_id=? order by v.word_num",b));
        }catch(Exception e){warnings.add(e.toString());}
        try{
            Path tmp=root.resolve("sync.tmp");
            json.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(),report);
            Files.move(tmp,root.resolve("sync.json"),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        }catch(Exception e){System.err.println("ERP sync: "+e.getMessage());}
    }
}
