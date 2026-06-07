create table HabitGroups (
    id integer primary key autoincrement,
    uuid text,
    name text,
    description text,
    color integer,
    position integer,
    parent_uuid text references HabitGroups(uuid)
);

alter table Habits add column group_uuid text references HabitGroups(uuid);
