package pl.nenko.client.module;

/**
 * Styl waypointu: zestaw wygladu (nazwa na znaczniku, rozmiary, kolor, ikona). Pola publiczne, bo zapisuja sie do JSON-a.
 * Pierwszy styl na liscie to wbudowany "Nenko" - nie da sie go edytowac ani usunac.
 */
public class WaypointStyle {
    public String name = "Style";
    public boolean showName = true;
    public boolean showIcon = true;
    public boolean showDistance = true;
    public int size = 100;
    public int textSize = 100;
    public int color = 0xFF2ECC71;
    /** Id przedmiotu uzytego jako ikona; puste = pierwsza litera nazwy waypointu. */
    public String icon = "";

    public WaypointStyle() {
    }

    public WaypointStyle(String name) {
        this.name = name;
    }

    public static WaypointStyle builtIn() {
        return new WaypointStyle("Nenko");
    }

    /** Kopiuje wyglad tego stylu do waypointu (nazwa i pozycja waypointu zostaja). */
    public void applyTo(Waypoint waypoint) {
        waypoint.showName = showName;
        waypoint.showIcon = showIcon;
        waypoint.showDistance = showDistance;
        waypoint.size = size;
        waypoint.textSize = textSize;
        waypoint.color = color;
        waypoint.icon = icon;
    }

    /** Zapisuje wyglad waypointu do tego stylu (bez nazwy). */
    public void copyLookFrom(Waypoint waypoint) {
        showName = waypoint.showName;
        showIcon = waypoint.showIcon;
        showDistance = waypoint.showDistance;
        size = waypoint.size;
        textSize = waypoint.textSize;
        color = waypoint.color;
        icon = waypoint.icon == null ? "" : waypoint.icon;
    }

    public WaypointStyle copy(String newName) {
        WaypointStyle style = new WaypointStyle(newName);
        style.showName = showName;
        style.showIcon = showIcon;
        style.showDistance = showDistance;
        style.size = size;
        style.textSize = textSize;
        style.color = color;
        style.icon = icon;
        return style;
    }

    /** Waypoint-podglad o wygladzie stylu (do rysowania w kreatorze i na liscie stylow). */
    public Waypoint toWaypoint() {
        Waypoint waypoint = new Waypoint();
        waypoint.name = name;
        applyTo(waypoint);
        return waypoint;
    }
}
