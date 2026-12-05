package local.ozonclean;
public class CloseRulesTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        check(CloseRules.title(" Поблагодарите\u00a0продавца "));
        check(!CloseRules.title("Поблагодарите продавца и оцените товар"));
        check(CloseRules.closeLabel("Закрыть"));
        check(!CloseRules.closeLabel("Купить"));
        check(!CloseRules.closeLabel("Закрыть заказ"));
        check(CloseRules.closeId("ru.ozon.app.android:id/close_button"));
        check(!CloseRules.closeId("ru.ozon.app.android:id/checkout"));
        check(CloseRules.geometry(10,10,250,40,270,5,310,45,80,26));
        check(!CloseRules.geometry(10,10,250,40,270,140,310,180,80,26));
        check(!CloseRules.geometry(10,10,250,40,0,0,320,220,80,26));
        System.out.println("PASS: 10 pure Java rule checks");
    }
}
