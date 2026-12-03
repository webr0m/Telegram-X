import java.util.*;
import org.thunderdog.challegram.unsorted.BottomNavigationConfig;

public class BottomNavigationConfigTest {
  static int checks;
  static void check(boolean value,String message) {if(!value)throw new AssertionError(message);checks++;}
  static void equal(int[] actual,int...expected) {check(Arrays.equals(actual,expected),Arrays.toString(actual)+" != "+Arrays.toString(expected));}
  public static void main(String[] args) {
    equal(BottomNavigationConfig.normalize(new int[]{3,-9,3,2,99}),3,2);
    check(BottomNavigationConfig.normalize(new int[]{1}).length>=2,"corrupt short configuration recovered");
    equal(BottomNavigationConfig.normalize(new int[]{1,2,3,4,5,6,7,8}),1,2,3,4,5,6);
    equal(BottomNavigationConfig.replace(new int[]{1,2,3},0,3),3,2,1);
    equal(BottomNavigationConfig.replace(new int[]{1,2,3},1,7),1,7,3);
    equal(BottomNavigationConfig.move(new int[]{1,2,3},0,1),2,1,3);
    equal(BottomNavigationConfig.move(new int[]{1,2,3},0,-1),1,2,3);
    equal(BottomNavigationConfig.remove(new int[]{1,2},1),1,2);
    equal(BottomNavigationConfig.remove(new int[]{1,2,3},1),1,3);
    equal(BottomNavigationConfig.add(new int[]{1,2},10),1,2,10);
    equal(BottomNavigationConfig.add(new int[]{1,2},2),1,2);
    check(!BottomNavigationConfig.isDestination(8)&&!BottomNavigationConfig.isDestination(9),"fork-only destinations excluded");
    int[] defaults=BottomNavigationConfig.defaults();defaults[0]=-5;
    check(BottomNavigationConfig.defaults()[0]!=-5,"default array not exposed");
    Random random=new Random(1117);
    int[] state=BottomNavigationConfig.defaults();
    for(int i=0;i<2000;i++) {
      int[] before=state.clone();int index=random.nextInt(state.length+2)-1;int destination=random.nextInt(13)-1;
      int[] next;
      switch(random.nextInt(4)) {
        case 0: next=BottomNavigationConfig.add(state,destination);break;
        case 1: next=BottomNavigationConfig.remove(state,index);break;
        case 2: next=BottomNavigationConfig.replace(state,index,destination);break;
        default:next=BottomNavigationConfig.move(state,index,random.nextBoolean()?1:-1);
      }
      check(Arrays.equals(before,state),"operations preserve previous state");
      check(next.length>=2&&next.length<=6,"bounded navigation after edits");
      Set<Integer> ids=new HashSet<>();for(int id:next)check(BottomNavigationConfig.isDestination(id)&&ids.add(id),"valid unique destinations");
      check(Arrays.equals(next,BottomNavigationConfig.normalize(next)),"persisted round trip");
      state=next;
    }
    System.out.println("PASS "+checks+" navigation policy assertions (including 2000 edit sequences)");
  }
}
