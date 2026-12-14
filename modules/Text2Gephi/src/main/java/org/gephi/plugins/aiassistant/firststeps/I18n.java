package org.gephi.plugins.aiassistant.firststeps;

import java.text.MessageFormat;
import java.util.*;
import org.gephi.firststeps.Workflow;
import org.openide.util.NbBundle;

/** Gephi's NetBeans locale/branding/module loader; no independent language preference. */
public final class I18n {
    private I18n(){}
    public static String language(){return Workflow.language(Locale.getDefault());}
    public static String text(String key,Object... args){
        String value=NbBundle.getBundle(I18n.class).getString(key);
        return args.length==0?value:new MessageFormat(value,Locale.getDefault()).format(args);
    }
    public static Workflow workflow(){
        return Workflow.load((key,locale)->NbBundle.getBundle("org.gephi.firststeps.Bundle",Locale.forLanguageTag(locale),Workflow.class.getClassLoader()).getString(key));
    }
    public static String error(String code){
        String key=switch(code){
            case "NO_VISIBLE_LINKS","NO_VISIBLE_NAMES","WORKSPACE_CHANGED","GRAPH_CHANGED","EMPTY_OR_HIDDEN_GRAPH","DIRECTED_GRAPH_REQUIRED","OVERWRITE_NOT_APPROVED","NO_COMMUNITY_ASSIGNMENTS","MISSING_COMMUNITY_ASSIGNMENT","COMMUNITIES_REQUIRE_NONMIXED_EDGES","UNSUPPORTED_COMMUNITY_WEIGHTS"->"ui.error."+code;
            case "USE_NATIVE_CONTROLS_FOR_LARGE_GRAPH","USE_NATIVE_LAYOUT_FOR_LARGE_GRAPH","USE_NATIVE_STATISTICS_FOR_LARGE_GRAPH"->"ui.error.large";
            case "EMPTY_EXPORT","INVALID_PNG","INVALID_SVG","EXPORT_POSTCONDITION_FAILED"->"ui.error.export";
            case "EXAMPLE_POSTCONDITION_FAILED","LABEL_POSTCONDITION_FAILED","LAYOUT_POSTCONDITION_FAILED","SIZE_POSTCONDITION_FAILED","NONFINITE_COORDINATE"->"ui.error.action";
            case "CANCELLABLE_MODULARITY_UNAVAILABLE","EXPORTER_UNAVAILABLE","FORCEATLAS2_UNAVAILABLE","LABELS_UNAVAILABLE","SETTING_UNAVAILABLE","ACTION_NOT_ALLOWED"->"ui.error.capability";
            default->"ui.unavailable";
        };
        return text(key);
    }
    public static String detail(String action,String value){
        if("NEW_WORKSPACE".equals(value))return text("ui.result.workspace");
        if(action.equals("example")&&"77 / 254".equals(value))return text("ui.result.example");
        if("CIRCLE".equals(value))return text("ui.result.circle");
        if(action.equals("layout")&&value.startsWith("ForceAtlas2 / "))return text("ui.result.layout",value.substring(14));
        if(Set.of("degree","inDegree","outDegree").contains(action)&&value.startsWith(action+" / ")){
            String id=action.equals("degree")?"total":action.equals("inDegree")?"incoming":"outgoing";
            return text("ui.result.degree",workflow().choice("sizes",id).label(language()),value.substring(action.length()+3));
        }
        if(Set.of("communities","reuseCommunities").contains(action)&&value.contains(" / "))return text(value.endsWith("FRESHNESS_UNKNOWN")?"ui.result.communitiesUnknown":"ui.result.communities",value.substring(0,value.indexOf(" / ")));
        if("LABELS_SHOWN".equals(value))return text("ui.result.labels");
        if(action.equals("spacing")&&"1.15".equals(value))return text("ui.result.spacing");
        return value; // User-selected file paths and user data are not translated.
    }
    public static String progress(String value){return "MODULARITY".equals(value)?text("ui.progress.communities"):text("ui.progress.iterations",value);}
}
