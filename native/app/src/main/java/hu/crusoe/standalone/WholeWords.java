package hu.crusoe.standalone;

/** Swaps the pieces of a message for the other language (Texts.t). */
final class WholeWords {
    private WholeWords(){}

    /** Whole words only: "Nyíl" is not to be found in "Nyílvessző". */
    static String swap(String text,String key,String by){
        int from=0,at=text.indexOf(key);
        if(at<0)return text;
        StringBuilder out=new StringBuilder();
        for(;at>=0;at=text.indexOf(key,at+1)){
            int end=at+key.length();
            if(at<from||joined(text,at)||joined(text,end))continue;
            out.append(text,from,at).append(by);
            from=end;
        }
        return out.append(text,from,text.length()).toString();
    }
    /** The place lies inside a word. */
    private static boolean joined(String text,int at){
        return at>0&&at<text.length()&&Character.isLetter(text.charAt(at-1))&&Character.isLetter(text.charAt(at));
    }
}
